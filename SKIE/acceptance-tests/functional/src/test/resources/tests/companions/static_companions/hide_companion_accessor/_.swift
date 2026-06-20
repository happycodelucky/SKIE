// All public companion members are lifted, so the static forms are used directly.
// The `.companion` accessor is marked swift-private but the static API works.
if A.shared == 42 && A.foo() == 1 {
    exit(0)
} else {
    fatalError("A.shared: \(A.shared), A.foo(): \(A.foo())")
}
