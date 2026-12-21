"use strict";
const $ = (id) => document.getElementById(id);
const labels = ["Getal", "Fizz", "Buzz", "FizzBuzz"];
const fmt = (v, d = 4) => v.toFixed(d).replace(".", ",");
const sum = (xs) => xs.reduce((a, b) => a + b, 0);
const dot = (xs, ys) => sum(xs.map((x, i) => x * ys[i]));
const winner = (xs) => xs.indexOf(Math.max(...xs));
const expected = (n) => (n % 15 === 0 ? 3 : n % 3 === 0 ? 1 : n % 5 === 0 ? 2 : 0);
const bits = (n) => n.toString(2).padStart(10, "0").split("").map(Number);
const display = (n, k) => (k === 0 ? String(n) : labels[k]);

function forward(m, n) {
  const x = bits(n);
  const z = m.w1.map((row, h) => dot(row, x) + m.b1[h]);
  const a = z.map((v) => Math.max(0, v));
  const s = m.w2.map((row, k) => dot(row, a) + m.b2[k]);
  const e = s.map((v) => Math.exp(v - Math.max(...s)));
  const p = e.map((v) => v / sum(e));
  return { x, z, a, s, e, p, k: winner(p) };
}
