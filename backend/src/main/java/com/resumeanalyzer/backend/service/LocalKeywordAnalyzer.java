package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Last-resort, no-network keyword matcher used only when every Gemini model is
 * unavailable. It looks for a fixed vocabulary of common tech skills in the job
 * description, then checks which of them also appear in the resume. It cannot
 * judge content quality or rewrite bullets, so those parts are left empty and
 * the response is flagged aiUnavailable.
 */
public class LocalKeywordAnalyzer {

    static final int MAX_MISSING_SKILLS = 6;

    /** {display name, alias, alias...} - matching is case-insensitive on whole words. */
    private static final String[][] VOCABULARY = {
            {"Java"}, {"Python"}, {"JavaScript", "js", "ecmascript"}, {"TypeScript"}, {"C++"}, {"C#"},
            {"Golang"}, {"Rust"}, {"Kotlin"}, {"Swift"}, {"PHP"}, {"Ruby"}, {"Scala"}, {"R programming"},
            {"HTML"}, {"CSS"}, {"React", "reactjs", "react.js"}, {"Angular"}, {"Vue", "vuejs", "vue.js"},
            {"Next.js", "nextjs"}, {"Redux"}, {"Tailwind"}, {"Node.js", "nodejs"},
            {"Express.js", "expressjs", "express js"}, {"Spring Boot", "springboot"}, {"Spring Framework", "spring mvc", "spring security"},
            {"Hibernate"}, {"Django"}, {"Flask"}, {"FastAPI"}, {".NET", "dotnet"}, {"GraphQL"},
            {"REST APIs", "rest api", "restful", "rest apis"}, {"Microservices", "microservice"},
            {"SQL"}, {"MySQL"}, {"PostgreSQL", "postgres"}, {"MongoDB", "mongo"}, {"Redis"}, {"NoSQL"},
            {"Elasticsearch"}, {"Kafka"}, {"RabbitMQ"}, {"Docker"}, {"Kubernetes", "k8s"},
            {"AWS", "amazon web services"}, {"Azure"}, {"GCP", "google cloud"}, {"Terraform"},
            {"Jenkins"}, {"CI/CD", "ci cd"}, {"GitHub Actions"}, {"Git"}, {"Linux"}, {"Bash"},
            {"Machine Learning"}, {"Deep Learning"}, {"NLP", "natural language processing"},
            {"LLM", "llms", "large language models"}, {"Generative AI", "genai"}, {"Prompt Engineering"},
            {"TensorFlow"}, {"PyTorch"}, {"scikit-learn", "sklearn"}, {"Pandas"}, {"NumPy"},
            {"Data Structures"}, {"Algorithms"}, {"System Design"}, {"Object-Oriented Programming", "oop"},
            {"Design Patterns"}, {"Unit Testing", "junit", "pytest", "jest"}, {"Selenium"}, {"Agile", "scrum"},
            {"JIRA"}, {"Postman"}, {"Figma"}, {"Power BI"}, {"Tableau"}, {"Microsoft Excel", "ms excel"}, {"Data Analysis"},
            {"Data Visualization"}, {"Apache Spark", "pyspark"}, {"Hadoop"}, {"Airflow"}, {"ETL"}, {"OAuth"}, {"JWT"},
            {"Networking", "tcp/ip"}, {"Cybersecurity"}, {"Android"}, {"iOS"}, {"React Native"}, {"Flutter"},
            {"Firebase"}, {"WebSockets", "websocket"}, {"Multithreading", "concurrency"},
            {"Problem Solving"}, {"Communication"}, {"Teamwork"}, {"Leadership"}
    };

    private record Hit(String display, int firstPositionInJd) {
    }

    public GeminiContentAnalysisResponse analyze(String resumeText, String jobDescription) {
        String resume = lower(resumeText);
        String jd = lower(jobDescription);

        List<Hit> matched = new ArrayList<>();
        List<Hit> missing = new ArrayList<>();
        for (String[] entry : VOCABULARY) {
            int positionInJd = firstPosition(jd, entry);
            if (positionInJd < 0) {
                continue; // the job description doesn't ask for this skill
            }
            Hit hit = new Hit(entry[0], positionInJd);
            if (firstPosition(resume, entry) >= 0) {
                matched.add(hit);
            } else {
                missing.add(hit);
            }
        }

        // Skills mentioned earlier in the job description are usually more important.
        Comparator<Hit> byPosition = Comparator.comparingInt(Hit::firstPositionInJd);
        matched.sort(byPosition);
        missing.sort(byPosition);

        int total = matched.size() + missing.size();
        int percent = total == 0 ? 0 : Math.round(100f * matched.size() / total);

        GeminiContentAnalysisResponse response = new GeminiContentAnalysisResponse();
        response.setAiUnavailable(true);
        response.setKeywordMatchPercent(percent);
        response.setContentQualityScore(0);
        response.setMatchedKeywords(matched.stream().map(Hit::display).toList());
        response.setMissingSkills(missing.stream().map(Hit::display).limit(MAX_MISSING_SKILLS).toList());
        response.setWeakBullets(List.of());
        response.setOverallImpression(total == 0
                ? "The AI service is overloaded right now, and no well-known skills were recognised in this "
                        + "job description, so no estimate could be made. Please try again in a minute."
                : "The AI service is overloaded right now, so this is only a rough keyword estimate "
                        + "(" + matched.size() + " of " + total + " recognised skills from the job description "
                        + "found in your resume). Content quality, bullet rewrites and learning recommendations "
                        + "were not generated - please try again in a minute for the full analysis.");
        return response;
    }

    private static int firstPosition(String text, String[] terms) {
        int best = -1;
        for (String term : terms) {
            java.util.regex.Matcher m = patternFor(term).matcher(text);
            if (m.find() && (best < 0 || m.start() < best)) {
                best = m.start();
            }
        }
        return best;
    }

    /** Whole-word match, so "java" does not match "javascript" and "sql" does not match "mysql". */
    private static Pattern patternFor(String term) {
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(term.toLowerCase(Locale.ROOT)) + "(?![a-z0-9+#])");
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
