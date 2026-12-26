// noinspection JSUnusedGlobalSymbols

/**
 * Return the sign of the value.
 *
 * @param {bigint} value
 * @returns {-1|0|1}
 */
export function sign(value) {
    return cmp(value, 0n);
}

/**
 * Count the total number of bits in the value.
 *
 * @param {bigint} value
 * @returns {number}
 */
export function bitLength(value) {
    if (value < 0n) value = ~value;
    if (value === 0n) return 0;
    let low = 0n, high = 1n;
    while ((value >> high) !== 0n) high <<= 1n;
    while (high - low > 1n) {
        const mid = (low + high) >> 1n;
        if ((value >> mid) !== 0n) low = mid;
        else high = mid;
    }
    return Number(low) + 1;
}

/**
 * Count the number of set bits in the value.
 *
 * @param {bigint} value
 * @returns {number}
 */
export function bitCount(value) {
    let n = (value >= 0n ? value : ~value), bits;
    for (bits = 0; n > 0n; ++bits) n &= n - 1n;
    return bits
}

/**
 * Return the absolute value.
 *
 * @param {bigint} value
 * @returns {bigint}
 */
export function abs(value) {
    return value < 0n ? -value : value;
}

/**
 * Compute the `k`-th root of the number `n`.
 *
 * @param {bigint} value
 * @param {bigint} n
 * @returns {bigint}
 */
export function root(value, n) {
    if (value === 0n || value === 1n) return value;
    const x = abs(value);
    let low = 0n, high = x, mid;
    while (low <= high) {
        mid = (low + high) / 2n;
        switch (cmp(mid ** n, x)) {
            case -1:
                low = mid + 1n;
                break;
            case 1:
                high = mid - 1n;
                break;
            default:
                return value < 0n ? -mid : mid;
        }
    }
    return value < 0n ? -high : high;
}

/**
 * Compute the approximate square root of the value.
 *
 * @param {bigint} value
 * @returns {bigint}
 */
export function sqrt(value) {
    if (value < 2n) return value;
    if (value >= 16n) return root(value, 2n);
    return BigInt(Math.sqrt(Number(value)) | 0);
}

/**
 * Compare the two values.
 *
 * @param {bigint} a
 * @param {bigint} b
 * @returns {-1|0|1}
 */
export function cmp(a, b) {
    return a === b ? 0 : a < b ? -1 : 1;
}

/**
 * Find the Greatest Common Divisor of the two values.
 *
 * @param {bigint} a
 * @param {bigint} b
 * @returns {bigint}
 */
export function gcd(a, b) {
    if (b === 0n) return a;
    return gcd(b, a % b);
}

/**
 * Compute the value modulo `m`.
 *
 * @param {bigint} value
 * @param {bigint} m
 * @returns {bigint}
 */
export function mod(value, m) {
    const r = value % m;
    return r < 0n ? r + m : r;
}

/**
 * Raise the value to the `n`-th power modulo `m`.
 *
 * @param {bigint} value
 * @param {bigint} n
 * @param {bigint} m
 * @returns {bigint | null}
 */
export function modPow(value, n, m) {
    if (m === 1n) return 0n;
    let base;
    if (n < 0n) {
        base = modInverse(value, m);
        if (base === null) return null;
        n = -n;
    } else {
        base = mod(value, m);
    }
    let result = 1n;
    while (n > 0n) {
        if (n & 1n) result = result * base % m;
        base = base * base % m;
        n >>= 1n;
    }
    return result;
}

/**
 * Compute the modular multiplicative inverse of the value.
 *
 * @param {bigint} value
 * @param {bigint} m
 * @returns {bigint | null}
 */
export function modInverse(value, m) {
    if (m === 1n) return 0n;
    let r0 = mod(value, m), r1 = m, s0 = 1n, s1 = 0n;
    while (r1 !== 0n) {
        const q = r0 / r1;
        [r0, r1] = [r1, r0 - q * r1];
        [s0, s1] = [s1, s0 - q * s1];
    }
    return r0 === 1n ? mod(s0, m) : null;
}

/**
 * Raise the value to the `n`-th power.
 *
 * @param {bigint} value
 * @param {number} n
 * @returns {bigint}
 */
export function pow(value, n) {
    return value ** BigInt(n);
}

/**
 * Compute the base `b` integer logarithm of the value.
 *
 * @param {bigint} value
 * @param {number} b
 * @returns {number}
 */
export function log(value, b) {
    const guess = ((bitLength(value) - 1) / Math.log2(b)) | 0;
    const base = BigInt(b)
    const lowerBound = base ** BigInt(guess);
    if (lowerBound > value) return guess - 1;
    if (lowerBound * base <= value) return guess + 1;
    return guess;
}

/**
 * Convert a {@link BigInt} to an {@link Int8Array}.
 *
 * @param {bigint} value
 * @returns {Int8Array}
 */
export function toByteArray(value) {
    const length = (bitLength(value) >> 3) + 1;
    let size = 6;
    while (size < length) size *= 2;
    let chunks = [BigInt.asUintN(length * 8, value)];
    while (size > 6) {
        size /= 2;
        const bits = BigInt(size * 8);
        chunks = chunks.flatMap(c => [
          BigInt.asUintN(size * 8, c),
          c >> bits
        ]);
    }
    const arr = new Int8Array(length);
    let i = length - 1;
    for (const chunk of chunks) {
        let n = Number(chunk);
        for (let j = 0; j < size && i >= 0; ++j, --i) {
            arr[i] = n;
            n = Math.floor(n / 256);
        }
    }
    return arr;
}

/**
 * Convert a numeric {@link Array} to a {@link BigInt}.
 *
 * @param {number[] | ArrayLike<number>} bytes
 * @returns {bigint}
 */
export function fromByteArray(bytes) {
    let chunks = [];
    for (let end = bytes.length; end > 0; end -= 6) {
        let n = 0;
        for (let i = Math.max(end - 6, 0); i < end; ++i) n = n * 256 + (bytes[i] & 255);
        chunks.push(BigInt(n));
    }
    for (let bits = 48n; chunks.length > 1; bits *= 2n) {
        const merged = [];
        for (let i = 0; i < chunks.length; i += 2) {
            merged.push(((chunks[i + 1] ?? 0n) << bits) | chunks[i]);
        }
        chunks = merged;
    }
    return BigInt.asIntN(bytes.length * 8, chunks[0]);
}
