import json
from math import sqrt
from xkcd_colors import XKCD_COLORS  # Using your external custom module

# Global white reference (default to no correction)
WHITE_REF = (255, 255, 255)

def hex_to_rgb(hex_str):
    """Convert hex string to RGB tuple"""
    hex_str = hex_str.lstrip('#')
    return tuple(int(hex_str[i:i+2], 16) for i in (0, 2, 4))

def set_white_reference(r, g, b):
    """Set the white reference for lighting correction"""
    global WHITE_REF
    WHITE_REF = (r, g, b)

def apply_white_balance(r, g, b):
    """Apply white balance correction using stored reference"""
    r_w, g_w, b_w = WHITE_REF
    avg_ref = (r_w + g_w + b_w) / 3

    def correct_channel(value, ref):
        return min(255, max(0, int(value * (avg_ref / ref)))) if ref != 0 else value

    r_corr = correct_channel(r, r_w)
    g_corr = correct_channel(g, g_w)
    b_corr = correct_channel(b, b_w)

    return (r_corr, g_corr, b_corr)

def closest_color(rgb):
    min_colors = {}
    for color_name, hex_value in XKCD_COLORS.items():
        c_rgb = hex_to_rgb(hex_value)
        rd = (c_rgb[0] - rgb[0]) ** 2
        gd = (c_rgb[1] - rgb[1]) ** 2
        bd = (c_rgb[2] - rgb[2]) ** 2
        min_colors[(rd + gd + bd)] = color_name.replace("xkcd:", "")  # clean name

    return min_colors[min(min_colors.keys())]

def get_color_info(r, g, b):
    corrected_rgb = apply_white_balance(r, g, b)
    color_name = closest_color(corrected_rgb)
    hex_code = '#{:02x}{:02x}{:02x}'.format(*corrected_rgb)
    rgb_string = f"rgb({corrected_rgb[0]}, {corrected_rgb[1]}, {corrected_rgb[2]})"

    return json.dumps({
        "name": color_name,
        "hex": hex_code,
        "rgb": rgb_string
    })
