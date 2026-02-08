# Contributing

Thank you for your interest in contributing to Pokemon Vintage Tracker!

## Getting Started

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/your-feature`)
3. Make your changes
4. Run the build to verify everything compiles: `./gradlew :app:assembleDebug`
5. Commit your changes (`git commit -m 'Add your feature'`)
6. Push to the branch (`git push origin feature/your-feature`)
7. Open a Pull Request

## Development Guidelines

- Follow existing code patterns and architecture (MVVM + Clean Architecture)
- Use Jetpack Compose for all UI work
- Keep ViewModels thin — business logic belongs in domain layer rule engines
- Use Hilt for dependency injection
- All database access goes through repositories
- Debug logging must be gated behind `BuildConfig.DEBUG`

## Code Style

- Follow standard Kotlin coding conventions
- Use meaningful names for variables, functions, and classes
- Keep functions focused and concise

## Reporting Issues

- Use GitHub Issues to report bugs or request features
- Include steps to reproduce for bug reports
- Specify your Android version and device model when relevant
