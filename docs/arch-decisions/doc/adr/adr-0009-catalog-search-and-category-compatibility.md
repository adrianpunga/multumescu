# ADR-0009: Normalize catalog search and preserve category compatibility

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

Catalog users need to find listings with Romanian text and combine filters before
pagination. Existing listings and bookmarked searches use free-text category names.

## Decision

Use PostgreSQL unaccent with case folding for literal title and description search
and for category and locality comparisons. Apply filtering before sorting and
pagination. Use the same nine category options in the UI for publishing, editing
and filtering. Migration 0007 maps Mobilier to Furniture and Toy to Toys & Games.
The API recognizes both legacy aliases for writes and filters.

## Consequences

Migration 0006 requires permission to create the unaccent extension in public.
Substring search may scan rows as the catalog grows. Other legacy category values
remain editable. Migration 0007 increments the versions of rewritten listings.

## Supersedes

None.

## Superseded by

None.
