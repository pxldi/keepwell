# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin, Jetpack Compose, single-activity app. The user asked for "Android native only"; the Compose choice was delegated. Local-first: Room for data, DataStore for settings, WorkManager and AlarmManager for reminders, Glance for widgets later. No network, no account.

## Users

The owner first: one person who wants to keep good habits and stop putting things off. Public second: the app is open source and anyone may install it, but a feature earns its place by helping the owner in daily use.

## Product Purpose

A gamified habit tracker that also fights procrastination. Doing habits and focus sessions earns a currency; the currency buys things the user places in a small world they own. The world is the reason to come back. Success: the owner opens it daily, keeps more habits, and starts dreaded tasks sooner.

## Positioning

The paid apps in this niche (Monke: every feature behind a subscription, 3.0 on Play; Finch, Focus Friend and Forest: upsells and paid skins are the top complaint) lock the game behind a paywall. This one is free, GPL-3.0, has no account and no tracking, and never takes back what the user built.

## Operating Context

- Daily check-ins on a phone, often in short bursts: tick a habit, glance at the world, leave.
- Focus sessions with the phone face-down or in hand, where leaving the app is the failure mode.
- The moment of procrastination: the user knows the task and cannot start it.

## Capabilities and Constraints

v1 pillars, confirmed:
1. Habits build a world: habits and tasks earn currency; a shop sells items; the user places items freely; collectable companions.
2. Focus timer with a companion that reacts; leaving early has a visible, gentle cost.
3. Start-helpers: a 2-minute start, splitting a task into tiny steps, one "now" task at a time.

Out of v1: app blocking and app limits (needs Accessibility or Usage Access permission).

Name: Wardian, after the sealed glass plant case. Currency: dew. World: glass vessels joined into a glasshouse. Companions: isopods first, more later.

## Brand Commitments

- GPL-3.0.
- No store release for now. Releases are GitHub Releases, installable through Obtainium; the README carries an Obtainium badge.
- Must not resemble Monke: no monkeys, bananas, islands-with-cartoon-animals look.

## Evidence on Hand

None. No users, ratings, testimonials or press exist. Do not invent any.

## Product Principles

- Nothing earned is ever taken away. A missed day costs momentum, never the world.
- Starting beats finishing: the smallest possible start is always one tap away.
- Every gamified layer serves a habit or a start; decoration that does neither is cut.
- Local and private by default.
