if A.shared.value == 42 {
    exit(0)
} else {
    fatalError("A.shared.value: \(A.shared.value)")
}
