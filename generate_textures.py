#!/usr/bin/env python3
"""Generate beautiful borderless inversion textures procedurally."""
import math
from PIL import Image, ImageDraw, ImageFilter

def radial_gradient(draw, cx, cy, r, color_inner, color_outer):
    for y in range(cy - r, cy + r + 1):
        for x in range(cx - r, cx + r + 1):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                t = d / r
                # smoothstep-ish
                t = 1 - (1 - t * t * (3 - 2 * t))
                r_col = int(color_inner[0] + (color_outer[0] - color_inner[0]) * t)
                g_col = int(color_inner[1] + (color_outer[1] - color_inner[1]) * t)
                b_col = int(color_inner[2] + (color_outer[2] - color_inner[2]) * t)
                a = int(255 * max(0, 1 - t))
                draw.point((x, y), fill=(r_col, g_col, b_col, a))

def generate_core():
    size = 128
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    cx, cy = size / 2, size / 2
    max_r = 54
    # Background starfield + dust
    import random
    random.seed(42)
    # 50 stars (increased density for larger texture)
    for _ in range(200):
        sx = random.randint(0, size - 1)
        sy = random.randint(0, size - 1)
        if math.hypot(sx - cx, sy - cy) < max_r + 20:
            brightness = random.randint(180, 255)
            draw.ellipse((sx - 1, sy - 1, sx + 1, sy + 1), fill=(brightness, brightness, 255, random.randint(100, 255)))
    # 80 dust glints (increased density)
    for _ in range(300):
        sx = random.randint(0, size - 1)
        sy = random.randint(0, size - 1)
        d = math.hypot(sx - cx, sy - cy)
        if d < max_r + 30:
            alpha = int(200 * max(0, 1 - d / (max_r + 30)))
            r_col = random.randint(200, 255)
            draw.ellipse((sx - 1, sy - 1, sx + 1, sy + 1), fill=(r_col, r_col, 220, alpha))
    # Vignette darkening
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - cx, y - cy)
            if d > max_r - 10:
                alpha_dark = int(120 * min(1, (d - (max_r - 10)) / 15))
                draw.point((x, y), fill=(20, 10, 30, alpha_dark))
    # Triple swirl layers
    for layer, (start_angle, color, thickness) in enumerate([
        (0, (150, 50, 220), 3),   # purple swirl
        (math.pi / 3, (50, 200, 220), 2), # cyan swirl
        (2 * math.pi / 3, (255, 215, 60), 2)  # gold swirl
    ]):
        for i in range(400):
            t = i / 400
            r = max_r * 0.4 + max_r * 0.35 * t
            angle = start_angle + 4 * math.pi * t + 0.3 * math.sin(8 * math.pi * t)
            x = cx + r * math.cos(angle)
            y = cy + r * math.sin(angle)
            # Draw small dots along swirl
            draw.ellipse((x - thickness, y - thickness, x + thickness, y + thickness), fill=color)
    # Inner cyan ring 42%
    ring_r = int(max_r * 0.42)
    for angle in [i * math.pi / 30 for i in range(60)]:
        x = cx + ring_r * math.cos(angle)
        y = cy + ring_r * math.sin(angle)
        draw.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(60, 230, 240))
    # Double gold rings 76% and 86%
    for pct in [0.76, 0.86]:
        ring_r = int(max_r * pct)
        for i in range(120):
            angle = i * 2 * math.pi / 120
            x = cx + ring_r * math.cos(angle)
            y = cy + ring_r * math.sin(angle)
            draw.ellipse((x - 1.5, y - 1.5, x + 1.5, y + 1.5), fill=(255, 200, 60))
    # Core white-yellow glow
    for r in range(12, 0, -1):
        alpha = int(255 * (r / 12))
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 245, 180, alpha))
    # Specular highlight top-left + gold bottom-right
    # Top-left highlight
    draw.ellipse((cx - 22, cy - 22, cx - 8, cy - 8), fill=(255, 255, 255, 200))
    # Gold bottom-right
    draw.ellipse((cx + 14, cy + 14, cx + 22, cy + 22), fill=(255, 215, 60, 220))
    # Feathered transparent edge (12px beyond max_r 54)
    # We apply alpha gradient on outer ring using compositing
    # Since we already have dark vignette, we'll just fade out alpha from max_r outward
    feather_r = max_r + 12
    feather_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw_f = ImageDraw.Draw(feather_layer)
    for d in range(max_r, feather_r + 1):
        alpha = int(255 * max(0, 1 - (d - max_r) / 12))
        # Draw small circles around ring to feather
        for angle in [i * math.pi / 60 for i in range(120)]:
            x = cx + d * math.cos(angle)
            y = cy + d * math.sin(angle)
            # Only draw within image
            if 0 <= x < size and 0 <= y < size:
                draw_f.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(255, 255, 255, alpha))
    # Combine feather onto core with alpha
    img = Image.alpha_composite(img, feather_layer)
    # Save
    img.save("src/main/resources/assets/magicalworld/textures/item/inversion_core.png", "PNG", compress_level=0)
    print("Saved inversion_core.png")

def generate_icon():
    size = 128
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    cx, cy = size / 2, size / 2
    max_r = 54
    # Background dark purple
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - cx, y - cy)
            if d < max_r + 25:
                alpha = int(255 * max(0, 1 - d / (max_r + 25)))
                r_col = int(60 + 60 * max(0, 1 - d / (max_r + 25)))
                b_col = int(100 + 80 * max(0, 1 - d / (max_r + 25)))
                draw.point((x, y), fill=(r_col, 20, b_col, alpha))
    # 60 stars (increased)
    import random
    random.seed(99)
    for _ in range(200):
        sx = random.randint(0, size - 1)
        sy = random.randint(0, size - 1)
        d = math.hypot(sx - cx, sy - cy)
        if d < max_r + 15:
            alpha = int(255 * max(0, 1 - d / (max_r + 15)))
            draw.ellipse((sx - 1, sy - 1, sx + 1, sy + 1), fill=(255, 240, 180, alpha))
    # Swirls more magenta/gold
    for layer, (start_angle, color, thickness) in enumerate([
        (0, (220, 30, 140), 3),   # magenta
        (math.pi / 2, (255, 215, 60), 3), # gold
        (math.pi, (255, 180, 220), 2)  # pink
    ]):
        for i in range(180):
            t = i / 180
            r = max_r * 0.35 + max_r * 0.4 * t
            angle = start_angle + 3.5 * math.pi * t
            x = cx + r * math.cos(angle)
            y = cy + r * math.sin(angle)
            draw.ellipse((x - thickness, y - thickness, x + thickness, y + thickness), fill=color)
    # Double gold rings
    for pct in [0.76, 0.86]:
        ring_r = int(max_r * pct)
        for i in range(100):
            angle = i * 2 * math.pi / 100
            x = cx + ring_r * math.cos(angle)
            y = cy + ring_r * math.sin(angle)
            draw.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(255, 210, 60))
    # Core glow white-pink
    for r in range(14, 0, -1):
        alpha = int(255 * (r / 14))
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 230, 240, alpha))
    # Specular highlight top-left gold bottom-right
    draw.ellipse((cx - 24, cy - 24, cx - 10, cy - 10), fill=(255, 255, 255, 180))
    draw.ellipse((cx + 12, cy + 12, cx + 24, cy + 24), fill=(255, 215, 60, 200))
    # Transparent feather edge 12px beyond max_r 54
    feather_r = max_r + 12
    feather_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw_f = ImageDraw.Draw(feather_layer)
    for d in range(max_r, feather_r + 1):
        alpha = int(255 * max(0, 1 - (d - max_r) / 12))
        for angle in [i * math.pi / 60 for i in range(120)]:
            x = cx + d * math.cos(angle)
            y = cy + d * math.sin(angle)
            if 0 <= x < size and 0 <= y < size:
                draw_f.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(255, 255, 255, alpha))
    img = Image.alpha_composite(img, feather_layer)
    img.save("src/main/resources/assets/magicalworld/textures/item/icon.png", "PNG", compress_level=0)
    print("Saved icon.png")

if __name__ == "__main__":
    generate_core()
    generate_icon()
