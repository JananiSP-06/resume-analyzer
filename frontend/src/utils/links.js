export const youtubeSearchUrl = (query) =>
  `https://www.youtube.com/results?search_query=${encodeURIComponent(query || 'programming tutorial')}`;

/**
 * courseSuggestion comes back as "<Platform>: <course name>" (e.g.
 * "Udemy: The Complete React Developer Course") since the Gemini prompt
 * only allows Udemy, Coursera, or NPTEL. This routes the search to that
 * platform's own search page instead of a generic Google search, so the
 * link lands somewhere directly useful.
 */
export const courseSearchUrl = (courseSuggestion) => {
  if (!courseSuggestion) return 'https://www.google.com/search?q=online+course';
  const [platform, ...rest] = courseSuggestion.split(':');
  const courseName = (rest.join(':') || courseSuggestion).trim();
  const query = encodeURIComponent(courseName);

  switch (platform.trim().toLowerCase()) {
    case 'udemy':
      return `https://www.udemy.com/courses/search/?q=${query}`;
    case 'coursera':
      return `https://www.coursera.org/search?query=${query}`;
    case 'nptel':
      return `https://onlinecourses.nptel.ac.in/explorer?searchText=${query}`;
    default:
      return `https://www.google.com/search?q=${encodeURIComponent(courseSuggestion + ' course')}`;
  }
};