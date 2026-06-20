// The lifted static `foo()` coexists with the instance method `foo()`.
if A().foo() == 1 && A.foo() == 2 {
    exit(0)
} else {
    fatalError("A().foo(): \(A().foo()), A.foo(): \(A.foo())")
}
