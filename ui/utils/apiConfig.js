// Default to same-origin so Docker/Spring-served deployments use the host port
// that the browser was loaded from. For a separate frontend dev server, override
// with API_BASE=http://localhost:8080 npm run dev.
export const API_BASE =
    typeof process !== "undefined" && process.env?.API_BASE ? process.env.API_BASE : "";
