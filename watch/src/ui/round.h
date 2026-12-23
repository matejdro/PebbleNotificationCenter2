#pragma once
#include <pebble.h>

// Helpers for laying out content on round displays (chalk, gabbro / Pebble Round 2).

// Integer square root: the largest x with x * x <= value (0 for value <= 0), by Newton's method, so the layout needs
// no floating point.
static inline int32_t round_isqrt(const int32_t value)
{
    if (value <= 0)
    {
        return 0;
    }

    int32_t x = value;
    int32_t y = (x + 1) / 2;
    while (y < x)
    {
        x = y;
        y = (x + value / x) / 2;
    }
    return x;
}

// Half of the visible horizontal span of the circular display at the given row
static inline int16_t round_half_chord(const int16_t display_size, const int16_t y)
{
    const int32_t radius = display_size / 2;
    const int32_t dy = radius - y;
    return (int16_t)round_isqrt(radius * radius - dy * dy);
}
