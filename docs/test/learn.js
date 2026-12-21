"use strict";

// Bereken eerst beide gradiënten met de oude gewichten.
function gradients(m, f, target) {
  const error = f.p.slice();
  error[target] -= 1;
  const slope = f.a.map((v, i) => (v > 0 ? sum(error.map((d, k) => d * m.w2[k][i])) : 0));
  return { error, slope };
}

function applyStep(m, f, { error, slope }, rate) {
  m.w1.forEach((row, i) => {
    if (slope[i] === 0) return;
    row.forEach((v, j) => (row[j] -= rate * slope[i] * f.x[j]));
    m.b1[i] -= rate * slope[i];
  });
  m.w2.forEach((row, k) => {
    row.forEach((v, j) => (row[j] -= rate * error[k] * f.a[j]));
    m.b2[k] -= rate * error[k];
  });
}

// Dezelfde XorWow-reeks en Fisher-Yates-volgorde als Kotlin Random(42).
function trainingOrder() {
  let x = 42,
    y = 0,
    z = 0,
    w = 0,
    v = ~x,
    counter = x << 10;
  function next() {
    const t = x ^ (x >>> 2);
    x = y;
    y = z;
    z = w;
    w = v;
    v = v ^ (v << 4) ^ (t ^ (t << 1));
    counter = (counter + 362437) | 0;
    return (v + counter) | 0;
  }
  for (let i = 0; i < 64; i++) next();
  function below(limit) {
    if ((limit & (limit - 1)) === 0) return next() >>> (32 - Math.log2(limit));
    let n;
    do {
      n = next() >>> 1;
    } while (n - (n % limit) + limit - 1 >= 2 ** 31);
    return n % limit;
  }
  const numbers = Array.from({ length: 923 }, (_, i) => 101 + i);
  return function shuffle() {
    for (let i = numbers.length - 1; i > 0; i--) {
      const j = below(i + 1);
      [numbers[i], numbers[j]] = [numbers[j], numbers[i]];
    }
    return numbers;
  };
}
