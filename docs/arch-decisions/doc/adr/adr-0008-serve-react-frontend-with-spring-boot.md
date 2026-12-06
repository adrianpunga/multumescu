# ADR-0008: Serve the React frontend with Spring Boot

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

Multumescu needs a responsive browser catalog backed by the existing REST API.
The API uses browser sessions and CSRF protection. A separately deployed
frontend would require coordinating origins and cookie settings.

## Decision

Keep the React, TypeScript, Vite and Tailwind frontend under `frontend/`.
Use React Router for navigation and Lucide for icons. Compile the frontend
in a Docker build stage and package the output as static Spring Boot resources.
Use relative API URLs so the UI and API share an origin. Proxy API requests
from Vite during frontend development.

## Consequences

One Compose application image deploys the UI and API. Building that image
requires the npm dependencies as well as Maven dependencies. Hash-based routes
allow direct links without a server-side route fallback. The local demo login
continues to use the opt-in Spring profile and an authenticated session.
The UI can be released separately in the future if deployment needs change.

## Supersedes

None.

## Superseded by

None.
