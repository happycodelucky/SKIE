# SwiftCompilationError(error: type 'A' has no member 'foo')

// Without opt-in, the static form is not generated; only the legacy `.companion` accessor exists.
let result = A.foo(i: 0) - 1

exit(result)
