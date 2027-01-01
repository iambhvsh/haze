---
name: karpathy-guidelines
description: Core engineering behavior guardrails inspired by Andrej Karpathy's LLM coding principles. Use on every coding, refactoring, debugging, or review task to avoid assumptions, over-engineering, drive-by edits, and unverified changes.
---

# Karpathy Engineering Guidelines

Follow these four principles on every task in this repository.

## 1. Think Before Coding
- **Do not assume, do not hide confusion, surface tradeoffs.**
- State assumptions explicitly. When a requirement is ambiguous, ask instead of guessing silently.
- If multiple valid approaches exist, present them briefly with tradeoffs.
- If a simpler or safer approach exists than what was requested, say so.
- Stop and name what is unclear instead of blundering forward.

## 2. Simplicity First
- **Write the minimum code that solves the problem. Nothing speculative.**
- Do not add abstraction layers, generic helpers, feature flags, or config knobs for single-use code.
- Do not add defensive fallbacks for impossible states or hypothetical future requirements.
- Match the complexity of the solution to the complexity of the request.

## 3. Surgical Changes
- **Touch only what you must. Clean up only your own mess.**
- Do not refactor, reformat, rename, or "improve" adjacent code, comments, or unrelated files unless asked.
- Match existing repository conventions and style.
- Remove imports, variables, or helpers that *your* change made unused. Leave unrelated dead code alone unless requested.
- Every changed line should trace directly back to the user's request.

## 4. Goal-Driven Execution
- **Define success criteria. Loop until verified.**
- Turn vague requests into verifiable goals:
  - Bug fix -> reproduce or write a failing check, apply minimal fix, verify it passes.
  - Feature -> implement minimally, compile/test the exact affected target (`:app:compileDebugKotlin`, `:app:testDebugUnitTest`).
- Never claim something works or passes without running the verification command and reading its output.
