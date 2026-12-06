# ADR-0007: Store listing photos on a configurable local volume

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

The responsive web catalog needs photos selected from a phone's camera or
gallery. Catalog cards need a smaller rendition. The first deployment can use a
single application instance. Object storage and database binary columns were
considered as alternatives.

## Decision

Store image files on a configurable persistent local volume and metadata in
PostgreSQL. Serve images and thumbnails through the application using
server-generated photo IDs. Allow public reads for public listings and restrict
photo mutations to listing owners. The first photo is the cover. Owners can move
another photo to the first position, and deleting the cover promotes the next
photo if one exists.

## Consequences

Back up and restore the volume together with the database. Keep upload files
outside the public web root and generate storage paths from server-side IDs.
Coordinate file cleanup with committed database changes, including when the
listing is deleted. Shared storage or an alternative adapter will be required
before running multiple application instances with independent volumes.

The additive metadata migration applies to existing listings without a backfill.
Rolling back the table removes photo metadata. Preserve the database and volume
before rollback. Photo endpoints and thumbnail processing follow the migration.

## Supersedes

None.

## Superseded by

None.
