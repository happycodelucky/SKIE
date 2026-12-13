do {
    try A.risky(shouldThrow: true)
    exit(1)
} catch {
}

do {
    let result = try A.risky(shouldThrow: false)
    exit(result == 42 ? 0 : 1)
} catch {
    exit(1)
}
