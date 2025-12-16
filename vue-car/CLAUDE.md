# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Install dependencies
npm install

# Development server with hot reload
npm run dev

# Production build (runs type-check + vite build in parallel)
npm run build

# Type checking only
npm run type-check

# Lint and auto-fix
npm run lint

# Format code with Prettier
npm run format

# Preview production build
npm run preview
```

## Architecture

This is a Vue 3 application built with Vite and TypeScript.

**Stack:**
- Vue 3 (Composition API)
- TypeScript with vue-tsc for type checking
- Pinia for state management
- Vue Router for routing
- ECharts for data visualization
- Socket.io client for real-time communication

**Project Structure:**
- `src/views/` - Page-level components (lazy-loaded routes)
- `src/components/` - Reusable UI components
- `src/stores/` - Pinia stores (uses Composition API style with `defineStore`)
- `src/router/` - Vue Router configuration
- `src/assets/` - Static assets and global CSS

**Path Alias:** `@` maps to `src/`

## Code Style

- No semicolons
- Single quotes
- 100 character line width
- ESLint with Vue and TypeScript configs
- Prettier for formatting (integrated with ESLint via skip-formatting)

**Node.js:** Requires Node ^20.19.0 or >=22.12.0
