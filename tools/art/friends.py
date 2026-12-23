"""The animals that move into the village with the gifts of full days (core/Gifts.kt, Friend).

Each stands on the ground facing +z and is built like a toy: a big round head on a small body, dark
bead eyes and rosy cheeks. They are drawn at the size of the hare and the robin of wilds.py and then
grow by GROW, so the owner can tell them apart from the village's usual camera."""
import math

from mathutils import Matrix

from kit import Model as Clay


GROW = 1.7


class Model(Clay):
    """The gift screen and the album show these up close, so every ball of some size is a fine one."""

    def ball(self, mat, at, r, squash=(1, 1, 1), rot=(0, 0, 0), fine=False):
        super().ball(mat, at, r, squash, rot, fine or r > 0.03)

    def join(self, name=None, parts=None):
        ob = super().join(name, parts)
        ob.data.transform(Matrix.Scale(GROW, 4) @ ob.matrix_world)
        ob.matrix_world = Matrix.Identity(4)
        return ob


def _face(m, y, z, wide, r=0.017, cheeks=True, nose="eye", snout=0.0):
    """Eyes, cheeks and nose on a head whose front lies at z."""
    for side in (-1, 1):
        m.rock("eye", (side * wide, y, z), r, squash=(1, 1.15, 0.7), seed=70, rough=0.0)
        if cheeks:
            m.ball("blush", (side * wide * 1.55, y - 0.034, z - 0.012), 0.02, squash=(1.1, 0.8, 0.5))
    if nose:
        m.rock(nose, (0, y - 0.022, z + 0.012 + snout), 0.014, squash=(1.2, 0.85, 0.8), seed=71, rough=0.0)


def _paws(m, mat, xs, zs, r=0.032):
    for x in xs:
        for z in zs:
            m.ball(mat, (x, r * 0.75, z), r, squash=(1, 0.8, 1.25))


def _ears(m, mat, inner, y, z, wide, size, lean=12):
    for side in (-1, 1):
        m.cone(mat, (side * wide, y, z), size, size * 2.1, rot=(-8, 0, side * -lean))
        m.cone(inner, (side * wide, y + size * 0.1, z + size * 0.42), size * 0.55, size * 1.3, rot=(-8, 0, side * -lean))


def hedgehog():
    m = Model("friend_hedgehog")
    m.ball("spine", (0, 0.13, -0.03), 0.14, squash=(1.0, 0.92, 1.12))
    # Short, blunt spines in rings over the back, leaning towards the tail.
    for ring, (up, n) in enumerate(((78, 5), (52, 10), (27, 13), (4, 13))):
        for i in range(n):
            turn = math.radians(360 * (i + ring * 0.5) / n)
            tilt = math.radians(up)
            d = (math.cos(tilt) * math.sin(turn), math.sin(tilt), math.cos(tilt) * math.cos(turn))
            if d[2] > 0.42:
                continue  # its face
            at = (d[0] * 0.135, 0.13 + d[1] * 0.125, -0.03 + d[2] * 0.15)
            tip = (at[0] + d[0] * 0.045, at[1] + d[1] * 0.045 + 0.008, at[2] + d[2] * 0.045 - 0.022)
            m.strut("spine_tip", at, tip, 0.024)
    m.ball("cream", (0, 0.115, 0.1), 0.082, squash=(1.0, 0.95, 0.95))
    m.cone("cream", (0, 0.1, 0.15), 0.045, 0.07, rot=(82, 0, 0))
    _face(m, 0.14, 0.168, 0.036, nose=None)
    m.ball("eye", (0, 0.108, 0.212), 0.018)
    for side in (-1, 1):
        m.ball("cream", (side * 0.07, 0.185, 0.075), 0.026, squash=(1, 1, 0.6))
    _paws(m, "cream", (-0.05, 0.05), (0.07, -0.08), 0.034)
    m.join()
    return m


def squirrel():
    m = Model("friend_squirrel")
    m.ball("squirrel", (0, 0.12, 0.0), 0.095, squash=(0.95, 1.15, 0.95))
    m.ball("cream", (0, 0.11, 0.045), 0.07, squash=(0.8, 1.05, 0.75))
    m.ball("squirrel", (0, 0.265, 0.03), 0.09, squash=(1.05, 0.92, 0.95))
    m.ball("cream", (0, 0.238, 0.085), 0.045, squash=(1.2, 0.8, 0.8))
    _ears(m, "squirrel", "cream", 0.325, 0.02, 0.05, 0.026)
    _face(m, 0.275, 0.11, 0.042)
    # The tail curls up behind and over.
    for y, z, r in ((0.06, -0.11, 0.055), (0.15, -0.16, 0.075), (0.26, -0.165, 0.09), (0.355, -0.12, 0.075), (0.39, -0.06, 0.045)):
        m.ball("squirrel", (0, y, z), r, squash=(0.8, 1.0, 1.0))
    m.ball("squirrel_tip", (0, 0.4, -0.03), 0.036)
    _paws(m, "squirrel", (-0.055, 0.055), (0.05,), 0.034)
    # An acorn held in both paws.
    m.ball("oak_pale", (0, 0.145, 0.125), 0.03, squash=(1, 1.15, 1))
    m.ball("spine", (0, 0.17, 0.125), 0.031, squash=(1.05, 0.55, 1.05))
    for side in (-1, 1):
        m.ball("squirrel", (side * 0.036, 0.15, 0.105), 0.022)
    m.join()
    return m


def fox():
    m = Model("friend_fox")
    m.ball("fox", (0, 0.13, -0.03), 0.105, squash=(0.9, 0.95, 1.35))
    m.ball("cream", (0, 0.125, 0.075), 0.065, squash=(0.9, 1.05, 0.7))
    m.ball("fox", (0, 0.265, 0.105), 0.105, squash=(1.12, 0.9, 0.95))
    for side in (-1, 1):
        m.ball("cream", (side * 0.055, 0.235, 0.165), 0.05, squash=(1.0, 0.75, 0.8))
    m.cone("cream", (0, 0.235, 0.17), 0.042, 0.075, rot=(86, 0, 0))
    _ears(m, "fox", "cream", 0.335, 0.09, 0.07, 0.042, lean=14)
    _face(m, 0.278, 0.2, 0.048, nose=None)
    m.ball("eye", (0, 0.24, 0.24), 0.017)
    for y, z, r in ((0.13, -0.16, 0.045), (0.15, -0.2, 0.06), (0.18, -0.24, 0.07), (0.215, -0.275, 0.073), (0.25, -0.305, 0.066)):
        m.ball("fox", (0, y, z), r)
    m.ball("cream", (0, 0.285, -0.325), 0.05, squash=(0.9, 1.1, 0.9))
    for x in (-0.055, 0.055):
        for z in (0.06, -0.12):
            m.block("fox_sock", (x, 0.045, z), (0.048, 0.09, 0.052))
    m.join()
    return m


def duckling():
    m = Model("friend_duckling")
    m.ball("duck", (0, 0.1, -0.02), 0.1, squash=(0.95, 0.82, 1.2))
    m.cone("duck", (0, 0.12, -0.11), 0.045, 0.08, rot=(-55, 0, 0))
    m.ball("duck", (0, 0.225, 0.045), 0.082)
    for side in (-1, 1):
        m.ball("duck_dark", (side * 0.088, 0.11, -0.025), 0.05, squash=(0.42, 0.75, 1.2))
        m.block("bill", (side * 0.035, 0.012, 0.035), (0.045, 0.022, 0.07))
        m.block("bill", (side * 0.035, 0.03, 0.01), (0.02, 0.05, 0.02))
    m.block("bill", (0, 0.21, 0.135), (0.06, 0.022, 0.055), top=(0.8, 0.85))
    _face(m, 0.24, 0.115, 0.04, nose=None)
    # A tuft on its head.
    m.cone("duck", (0, 0.295, 0.035), 0.016, 0.05, rot=(-25, 0, 0))
    m.join()
    return m


def cat():
    m = Model("friend_cat")
    m.ball("cat", (0, 0.12, -0.02), 0.1, squash=(0.92, 1.05, 1.1))
    m.ball("cream", (0, 0.12, 0.055), 0.062, squash=(0.85, 1.1, 0.7))
    m.ball("cat", (0, 0.255, 0.05), 0.1, squash=(1.12, 0.9, 0.95))
    m.ball("cream", (0, 0.228, 0.118), 0.045, squash=(1.25, 0.75, 0.75))
    _ears(m, "cat", "blush", 0.325, 0.045, 0.066, 0.036, lean=14)
    _face(m, 0.268, 0.138, 0.046, nose="blush")
    for x in (-0.03, 0.0, 0.03):
        m.block("cat_dark", (x, 0.342 - abs(x) * 0.5, 0.075), (0.012, 0.012, 0.05), rot=(28, 0, 0))
    for y, z, x in ((0.06, -0.11, 0.01), (0.075, -0.14, 0.03), (0.1, -0.16, 0.052), (0.13, -0.17, 0.07), (0.162, -0.172, 0.08), (0.195, -0.165, 0.085)):
        m.ball("cat", (x, y, z), 0.031, fine=True)
    m.ball("cat_dark", (0.085, 0.225, -0.152), 0.031, fine=True)
    _paws(m, "cream", (-0.045, 0.045), (0.06,), 0.036)
    _paws(m, "cat", (-0.075, 0.075), (-0.02,), 0.045)
    m.join()
    return m


def owl():
    m = Model("friend_owl")
    m.ball("owl", (0, 0.17, 0), 0.135, squash=(0.95, 1.18, 0.88))
    m.ball("cream", (0, 0.13, 0.055), 0.092, squash=(0.9, 1.05, 0.72))
    for i, (x, y) in enumerate(((-0.035, 0.15), (0.035, 0.15), (0, 0.11), (-0.04, 0.075), (0.04, 0.075))):
        m.ball("owl", (x, y, 0.121 - abs(y - 0.12) * 0.25), 0.013, squash=(1.3, 0.7, 0.5))
    for side in (-1, 1):
        m.ball("cream", (side * 0.052, 0.245, 0.085), 0.055, squash=(1, 1, 0.5))
        m.rock("eye", (side * 0.05, 0.248, 0.114), 0.026, squash=(1, 1, 0.5), seed=72, rough=0.0)
        m.rock("white", (side * 0.05 + 0.009, 0.258, 0.127), 0.008, squash=(1, 1, 0.5), seed=73, rough=0.0)
        m.ball("owl_dark", (side * 0.125, 0.16, -0.005), 0.075, squash=(0.32, 1.25, 0.85), rot=(0, 0, side * 8))
        m.cone("owl_dark", (side * 0.075, 0.3, 0.03), 0.028, 0.06, rot=(0, 0, side * -22))
        m.ball("bill", (side * 0.045, 0.016, 0.055), 0.028, squash=(1.1, 0.6, 1.3))
    m.cone("bill", (0, 0.225, 0.112), 0.017, 0.045, rot=(140, 0, 0))
    m.join()
    return m


def badger():
    m = Model("friend_badger")
    m.ball("badger", (0, 0.125, -0.04), 0.125, squash=(1.0, 0.88, 1.3))
    m.ball("white", (0, 0.23, 0.12), 0.095, squash=(1.08, 0.85, 1.0))
    m.ball("white", (0, 0.205, 0.195), 0.05, squash=(1.0, 0.8, 0.95))
    # The two dark stripes run from the ears over the eyes to the muzzle.
    for side in (-1, 1):
        m.ball("badger_dark", (side * 0.05, 0.25, 0.135), 0.075, squash=(0.42, 0.74, 1.06), rot=(8, side * 8, 0))
        m.ball("badger_dark", (side * 0.075, 0.305, 0.09), 0.028)
        m.ball("white", (side * 0.077, 0.312, 0.1), 0.016)
        m.rock("white", (side * 0.052, 0.252, 0.213), 0.012, squash=(1, 1, 0.5), seed=74, rough=0.0)
        m.rock("eye", (side * 0.052, 0.251, 0.219), 0.0095, squash=(1, 1, 0.6), seed=75, rough=0.0)
    m.ball("eye", (0, 0.213, 0.243), 0.02, squash=(1.2, 0.85, 0.8))
    m.ball("white", (0, 0.13, -0.2), 0.045)
    _paws(m, "badger_dark", (-0.065, 0.065), (0.045, -0.12), 0.05)
    m.join()
    return m


def lamb():
    m = Model("friend_lamb")
    m.ball("wool", (0, 0.17, -0.04), 0.115, squash=(1.0, 0.9, 1.2))
    for x, y, z, r in ((0.075, 0.2, 0.02, 0.06), (-0.075, 0.2, 0.02, 0.06), (0.08, 0.19, -0.1, 0.065), (-0.08, 0.19, -0.1, 0.065),
                       (0, 0.245, -0.03, 0.07), (0, 0.23, -0.12, 0.065), (0.06, 0.12, -0.04, 0.06), (-0.06, 0.12, -0.04, 0.06), (0, 0.17, -0.175, 0.05)):
        m.ball("wool", (x, y, z), r)
    m.ball("lamb_face", (0, 0.265, 0.115), 0.08, squash=(0.95, 1.0, 0.95))
    for x, y, z, r in ((0, 0.345, 0.09, 0.045), (0.04, 0.33, 0.085, 0.036), (-0.04, 0.33, 0.085, 0.036)):
        m.ball("wool", (x, y, z), r)
    for side in (-1, 1):
        m.ball("lamb_face", (side * 0.095, 0.275, 0.09), 0.034, squash=(1.3, 0.55, 0.7), rot=(0, 0, side * -22))
        for z in (0.04, -0.12):
            m.block("lamb_leg", (side * 0.055, 0.055, z), (0.042, 0.11, 0.044))
    _face(m, 0.272, 0.183, 0.036, nose="blush")
    m.join()
    return m


def fawn():
    m = Model("friend_fawn")
    m.ball("fawn", (0, 0.215, -0.04), 0.095, squash=(0.9, 0.9, 1.45))
    for x, y, z in ((0.05, 0.285, -0.02), (-0.045, 0.288, -0.06), (0.04, 0.283, -0.11), (-0.06, 0.27, 0.01), (0.068, 0.255, -0.07), (-0.066, 0.262, -0.125)):
        m.ball("cream", (x, y, z), 0.013, squash=(1, 0.6, 1))
    m.strut("fawn", (0, 0.24, 0.05), (0, 0.345, 0.1), 0.07)
    m.ball("fawn", (0, 0.385, 0.115), 0.085, squash=(1.0, 0.95, 1.0))
    m.ball("cream", (0, 0.36, 0.18), 0.045, squash=(1.0, 0.8, 0.95))
    for side in (-1, 1):
        m.ball("fawn", (side * 0.105, 0.435, 0.085), 0.046, squash=(1.25, 0.5, 0.75), rot=(0, 0, side * 28))
        m.ball("blush", (side * 0.107, 0.437, 0.1), 0.026, squash=(1.25, 0.5, 0.6), rot=(0, 0, side * 28))
        m.cone("oak_pale", (side * 0.035, 0.455, 0.1), 0.014, 0.05, rot=(0, 0, side * -10))
        for z in (0.045, -0.13):
            m.block("fawn", (side * 0.045, 0.1, z), (0.036, 0.17, 0.038), top=(1.15, 1.15))
            m.block("spine", (side * 0.045, 0.018, z), (0.04, 0.036, 0.044))
    m.ball("cream", (0, 0.235, -0.17), 0.034)
    _face(m, 0.4, 0.19, 0.045, nose=None)
    m.ball("eye", (0, 0.372, 0.222), 0.016, squash=(1.2, 0.85, 0.8))
    m.join()
    return m


def bear():
    m = Model("friend_bear")
    m.ball("bear", (0, 0.17, -0.02), 0.15, squash=(1.0, 1.05, 0.95))
    m.ball("bear_light", (0, 0.16, 0.07), 0.1, squash=(0.9, 1.0, 0.6))
    m.ball("bear", (0, 0.365, 0.035), 0.12, squash=(1.1, 0.92, 0.95))
    m.ball("bear_light", (0, 0.335, 0.13), 0.052, squash=(1.2, 0.85, 0.8))
    for side in (-1, 1):
        m.ball("bear", (side * 0.09, 0.465, 0.02), 0.042)
        m.ball("bear_light", (side * 0.09, 0.465, 0.042), 0.026, squash=(1, 1, 0.6))
        m.ball("bear", (side * 0.14, 0.2, 0.05), 0.05, squash=(0.8, 1.35, 0.9), rot=(-35, 0, side * 22))
        m.ball("bear", (side * 0.075, 0.045, 0.1), 0.055, squash=(0.95, 0.85, 1.2))
        m.ball("bear_light", (side * 0.075, 0.05, 0.158), 0.03, squash=(1, 1, 0.45))
    _face(m, 0.378, 0.142, 0.052, r=0.018, nose=None)
    m.ball("eye", (0, 0.352, 0.172), 0.02, squash=(1.25, 0.85, 0.8))
    m.join()
    return m


FRIENDS = {
    "friend_hedgehog": hedgehog, "friend_squirrel": squirrel, "friend_fox": fox, "friend_duckling": duckling,
    "friend_cat": cat, "friend_owl": owl, "friend_badger": badger, "friend_lamb": lamb, "friend_fawn": fawn, "friend_bear": bear,
}
