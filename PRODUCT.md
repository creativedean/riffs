# Product

> [Português](PRODUCT.pt.md)


## Purpose

Riffs is a personal Android application that stores links to songs, albums and playlists and brings them back to the user on the date they choose. Saving music is easy; rediscovering it at the right moment should be too. The cycle of save, schedule, notify and revisit works without the Internet and without an account.

## Users

An individual user who discovers music on streaming services, social networks, conversations or browsers and wants to return to it later, without keeping lists by hand. Out of scope: teams, public profiles and any social use.

## Problem

Links end up scattered across notes, conversations, playlists and favourites, with no way to define when they should return to attention. Many contents saved to listen to later are forgotten.

## Principles

1. **Capture with the least friction**, because the user is in another application when they find the content (Android share).
2. **Music memory belongs to the user**: local and exportable data, without an external account.
3. **The user controls time**: dates, recurrence, postponement and completion are theirs.
4. **Offline-first**, because the essential features cannot depend on the network.
5. **Optional integrations**: a Spotify or Google Drive failure does not compromise the essentials.
6. **Simplicity before complexity**, because the first version solves a single cycle well.

Detail and requirements: `docs/prd.md`.

## Success

Success is personal: over four weeks, the application is opened at least once a week and at least one reminder is completed. If that does not happen, the MVP has failed as a product even if the functional criteria pass.

## Platform and delivery

Android, native application. The stack is Kotlin, Jetpack Compose and Room, justified in [ADR 0005](./docs/adr/0005-native-kotlin-stack.md) and described in `docs/ARCHITECTURE.md`. The first distribution is personal, by direct installation; public publication is left for later (PRD D-010).

## Non-goals

- Replace Spotify or another streaming service, or play music.
- Host audio files.
- Build a social network or public profiles.
- Require a remote account or own server to schedule reminders.
- Guarantee that an external service keeps links accessible.

## Anti-references

Riffs is not:

- a social feed or a place to share taste publicly;
- a gamified habit tracker;
- a copy of a streaming application's library or player.
