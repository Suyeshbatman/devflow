// [IMPORT] Test building blocks: describe = a group, it = one test, expect = an assertion.
import { describe, expect, it } from 'vitest'
import { MAX_LINES, cartReducer, clampQuantity } from './cartReducer'
import type { CartItem } from './cartReducer'

// [FUNCTION] A small helper: the product part of a cart line.
const product = (id: string) => ({ productId: id, name: `Product ${id}`, price: 10 })

// [DESCRIBE] A named group of related tests (shows up as a heading in the output).
describe('cartReducer', () => {
    // [TEST] One behavior per test, named as a sentence.
    it('adds a new line', () => {
        // Arrange + Act
        const next = cartReducer([], { type: 'add', item: product('a'), quantity: 2 })
        // Assert. toEqual compares CONTENTS (deeply), not object identity.
        expect(next).toEqual([{ productId: 'a', name: 'Product a', price: 10, quantity: 2 }])
    })

    it('increases the quantity when the same product is added again', () => {
        const once = cartReducer([], { type: 'add', item: product('a'), quantity: 2 })
        const twice = cartReducer(once, { type: 'add', item: product('a'), quantity: 3 })
        expect(twice).toHaveLength(1) // still ONE line (the backend rejects duplicate lines)
        expect(twice[0].quantity).toBe(5)
    })

    it('never goes above 100 of one product', () => {
        const start: CartItem[] = [{ ...product('a'), quantity: 99 }]
        const next = cartReducer(start, { type: 'add', item: product('a'), quantity: 5 })
        expect(next[0].quantity).toBe(100)
    })

    it('refuses a new product when the cart already has 20 different products', () => {
        // [ARRAY] Array.from({ length: 20 }, fn) builds 20 elements by calling fn with each index.
        const full: CartItem[] = Array.from({ length: MAX_LINES }, (_, i) => ({ ...product(`p${i}`), quantity: 1 }))
        const next = cartReducer(full, { type: 'add', item: product('extra'), quantity: 1 })
        expect(next).toHaveLength(MAX_LINES)
        // toBe compares IDENTITY: "nothing changed" means the very same array comes back.
        expect(next).toBe(full)
    })

    it('never modifies the previous state', () => {
        // Object.freeze makes an object read-only; in strict mode (all ES modules), writing to it THROWS.
        //   So if the reducer tried to change the old cart in place, this test would fail with a TypeError.
        const before = Object.freeze([Object.freeze({ ...product('a'), quantity: 1 })]) as CartItem[]
        const after = cartReducer(before, { type: 'setQuantity', productId: 'a', quantity: 7 })
        expect(before[0].quantity).toBe(1) // the old cart is untouched
        expect(after[0].quantity).toBe(7)  // the new cart has the change
        expect(after).not.toBe(before)     // and it's a NEW array
    })

    it('changes and removes lines', () => {
        const start: CartItem[] = [
            { ...product('a'), quantity: 1 },
            { ...product('b'), quantity: 1 },
        ]
        const changed = cartReducer(start, { type: 'setQuantity', productId: 'b', quantity: 4 })
        expect(changed.map((i) => i.quantity)).toEqual([1, 4])

        const removed = cartReducer(changed, { type: 'remove', productId: 'a' })
        expect(removed.map((i) => i.productId)).toEqual(['b'])
    })

    it('clears everything', () => {
        expect(cartReducer([{ ...product('a'), quantity: 3 }], { type: 'clear' })).toEqual([])
    })
})

describe('clampQuantity', () => {
    // [PARAMETERIZED TEST] it.each runs the same test once per row (like JUnit's @ParameterizedTest).
    //   %s in the name is replaced by the row's values, so each case gets its own readable line.
    it.each([
        [0, 1],
        [-5, 1],
        [2.7, 2],
        [250, 100],
        [Number.NaN, 1],
    ])('turns %s into %s', (input, expected) => {
        expect(clampQuantity(input)).toBe(expected)
    })
})