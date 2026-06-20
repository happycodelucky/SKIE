if A.shared == 42 && A.foo(i: 1) == 2 {
    exit(0)
} else {
    fatalError("A.shared: \(A.shared), A.foo(i: 1): \(A.foo(i: 1))")
}
