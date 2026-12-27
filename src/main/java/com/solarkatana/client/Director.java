package com.solarkatana.client;

import com.solarkatana.Timeline;
import net.minecraft.world.phys.Vec3;

/** ผู้กำกับกล้อง: ช็อตต่อช็อต มีดอลลี่ เครน วนรอบ และเอียงกล้อง */
final class Director {
    record Shot(int id, Vec3 pos, Vec3 look, float roll) {}

    private static Vec3 orbit(Vec3 c, double angle, double radius, double height) {
        return c.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    static Shot sweep(Vec3 o, Vec3 dir, float t) {
        double base = Math.atan2(dir.z, dir.x);
        Vec3 body = o.add(0, 1.6, 0);
        if (t < 14) return new Shot(1, orbit(o, base + 0.35 - t * 0.02, 3.2, 1.2), body, -10);
        if (t < 26) return new Shot(2, orbit(o, base + 2.2 + (t - 14) * 0.09, 6, 0.4), body.add(0, 2, 0), 12);
        if (t < Timeline.SUN_END) {
            double k = Scenes.smooth((t - 26) / 14.0);
            return new Shot(3, orbit(o, base + Math.PI + k, 8 + 60 * k * k, 3 + 70 * k * k), body.add(0, 3, 0), 0);
        }
        if (t < Timeline.SWING - 4) return new Shot(4, orbit(o, base + 2.6 - (t - Timeline.SUN_END) * 0.02, 5, 2), body, -14);
        if (t < Timeline.SWING + 8) return new Shot(5, orbit(o, base + Math.PI + 0.25, 9, 3.5), body.add(dir.scale(10)), 6);
        if (t < Timeline.SWING + 45) {
            double k = Scenes.smooth((t - Timeline.SWING - 8) / 37.0);
            return new Shot(6, o.subtract(dir.scale(14 + 60 * k)).add(0, 10 + 80 * k, 0), o.add(dir.scale(30 + 80 * k)), 0);
        }
        double k = Scenes.smooth((t - Timeline.SWING - 45) / 35.0), a = base + Math.PI + 0.9 - k * 0.5;
        Vec3 mid = o.add(dir.scale(90));
        return new Shot(7, orbit(mid, a, 150 - 30 * k, 110 - 20 * k), mid, 4);
    }

    static Shot cut(Vec3 o, Vec3 dir, long seed, float t) {
        Vec3 c = o.add(0, Timeline.LIFT_HEIGHT, 0), hp = Scenes.hero(o, dir, seed, t).add(0, 1.6, 0);
        Vec3 vel = Scenes.hero(o, dir, seed, t + 0.6f).subtract(Scenes.hero(o, dir, seed, t - 0.6f));
        vel = vel.lengthSqr() < 0.01 ? c.subtract(hp).normalize() : vel.normalize();
        Vec3 side = vel.cross(new Vec3(0, 1, 0)).normalize();
        double base = Math.atan2(-dir.z, -dir.x), front = base + Math.PI;
        Vec3 plane = Scenes.planePos(c, dir, t);
        if (t < 20) return new Shot(1, orbit(hp, front + 0.5 - t * 0.015, 3.6 - t * 0.04, 0.1), hp, -8);
        if (t < 40) {
            double k = Scenes.smooth((t - 20) / 20.0);
            return new Shot(2, orbit(hp, base + k * 1.4, 4 + 28 * k, -0.5 + 12 * k), o.add(0, 2 + 10 * k, 0), 0);
        }
        if (t < 56) return new Shot(3, o.add(-dir.z * 22, 2, dir.x * 22), plane, 9);
        if (t < 74) return new Shot(4, plane.add(-dir.z * (80 - t), -18, dir.x * (80 - t)).add(dir.scale(40 - (t - 56) * 4)), plane, -12);
        if (t < 92) return new Shot(5, c.add(Timeline.sword(seed, 3, t).scale(1.15 - (t - 74) * 0.006)).add(0, 8, 0), c.add(Timeline.sword(seed, 3, t)), (t - 74) * 2);
        if (t < Timeline.LIFT - 14) return new Shot(6, orbit(c, base + 1 + (t - 92) * 0.04, 170, 60 - (t - 92) * 3), c, 0);
        if (t < Timeline.LIFT + 6) return new Shot(7, orbit(o, base + 1.55 - (t - Timeline.LIFT) * 0.012, 10, 1.6), o.add(0, 1.8 + Math.max(0, t - Timeline.LIFT) * 0.6, 0), -6);
        if (t < Timeline.LIFT + 30) return new Shot(8, orbit(o, front + 0.6, 7, 0.8), o.add(0, (t - Timeline.LIFT) * 1.45, 0), 12);
        if (t < Timeline.SLASH - 4) return new Shot(9, orbit(hp, base + (t - 155) * 0.1, 6, 0.3), hp.add(0, 1, 0), -10);
        if (t < Timeline.SLASH + 4) return new Shot(10, orbit(o, base + 1.7, 24, 2), hp, 5);
        if (t < Timeline.DIVE) {
            int i = Timeline.hitAt(t);
            double raw = (t - Timeline.hitStart(i)) / (Timeline.hitStart(i + 1) - Timeline.hitStart(i));
            double a = base + t * 0.04;
            if (i < Timeline.SLOW_HITS) { // สองช็อตต่อหนึ่งการฟัน: ยืนบนดาบ แล้วตามพุ่ง
                double p = Scenes.perch(i);
                Vec3 sword = c.add(Timeline.sword(seed, i, t)), away = sword.subtract(c).normalize();
                Vec3 lateral = away.cross(new Vec3(0, 1, 0)).normalize();
                if (raw < p + 0.04 && i > 0)
                    return new Shot(100 + i * 3, sword.add(away.scale(7)).add(lateral.scale(3 - raw * 8)).add(0, 2.2, 0), c.lerp(hp, 0.85), i % 2 == 0 ? 10 : -10);
                if (raw < 0.68) return switch (i % 4) {
                    case 0 -> new Shot(101 + i * 3, hp.subtract(vel.scale(11)).add(0, 3, 0), hp.add(vel.scale(8)), (float) (14 - 28 * raw));
                    case 1 -> new Shot(101 + i * 3, orbit(hp, a + raw * 6, 7, 1.5), hp, 0);
                    case 2 -> new Shot(101 + i * 3, orbit(c, a * 2, 17, 2), c.lerp(hp, 0.35), -14);
                    default -> new Shot(101 + i * 3, hp.add(side.scale(9)).add(vel.scale(5 - raw * 10)), hp, 8);
                };
                return switch (i % 3) {
                    case 0 -> new Shot(102 + i * 3, hp.add(vel.scale(12)).add(side.scale(3)), hp, 14);
                    case 1 -> new Shot(102 + i * 3, orbit(c, a, 55, -34), c.lerp(hp, 0.5), -12);
                    default -> new Shot(102 + i * 3, c.add(Timeline.sword(seed, i + 1, t)).add(side.scale(9)).add(0, 3, 0), hp, 6);
                };
            }
            boolean mid = i < Timeline.MID_HITS;
            float from = Timeline.hitStart(mid ? Timeline.SLOW_HITS : Timeline.MID_HITS), len = mid ? 16 : 20;
            int seg = (int) ((t - from) / len);
            double k = ((t - from) % len) / len;
            int kind = (mid ? new int[]{0, 7, 4, 8, 6, 2, 11, 3} : new int[]{1, 10, 3, 5, 2, 9, 12, 4, 13})[seg % (mid ? 8 : 9)];
            int id = (mid ? 200 : 300) + seg;
            Vec3 near = c.add(Timeline.sword(seed, seg * 11, t));
            return switch (kind) {
                case 0 -> new Shot(id, hp.subtract(vel.scale(14 - 7 * k)).add(0, 3, 0), hp.add(vel.scale(8)), (float) (12 - 24 * k));
                case 1 -> new Shot(id, orbit(c, a * 2, 175, 55 - 35 * k), c, 0);
                case 2 -> new Shot(id, orbit(c, -a * 3, 16, 3), c.lerp(hp, 0.3), -15);
                case 3 -> new Shot(id, orbit(c, a, 14, 180 - 70 * k), c, (float) (k * 160));
                case 4 -> new Shot(id, hp.add(side.scale(13 - 6 * k)).add(vel.scale(8 * k - 4)).add(0, 1, 0), hp, -8);
                case 5 -> new Shot(id, orbit(c, a, 60 - 25 * k, -36), c.lerp(hp, 0.2), (float) (18 - 36 * k));
                case 6 -> new Shot(id, hp.add(vel.scale(15 - 8 * k)).add(side.scale(3)).add(0, -1, 0), hp, 14);
                case 7 -> new Shot(id, orbit(hp, a + k * Math.PI * 2, 6.5, 2 - 3 * k), hp, 0);
                case 8 -> new Shot(id, hp.add(side.scale(3.5)).add(vel.scale(3 - 4 * k)).add(0, 0.4, 0), hp, (float) (-20 + 40 * k));
                case 9 -> new Shot(id, orbit(c, a, 70, -35 + 100 * k), c, 8);
                case 10 -> new Shot(id, orbit(c, a + k * 4, 150 - 128 * k, 50 - 45 * k), c, (float) (k * 25));
                case 12 -> new Shot(id, near.add(5 - 10 * k, 2, 5), c, -18); // มองจากข้างดาบที่กำลังร่วง
                case 13 -> new Shot(id, near.add(3, 6 - 9 * k, 3), near, (float) (k * 40));
                default -> new Shot(id, hp.subtract(vel.scale(4)).add(side.scale(1.8)).add(0, 1.2, 0), hp.add(vel.scale(12)), (float) (k * 360));
            };
        }
        Vec3 way = c.subtract(o.add(dir.scale(8))).normalize().scale(-1), flank = way.cross(new Vec3(0, 1, 0)).normalize();
        if (t < Timeline.DIVE + 14) return new Shot(400, orbit(hp, base + t * 0.2, 9, -4), hp, 15);
        if (t < Timeline.DIVE + 30) return new Shot(401, orbit(c, base + 1.6, 130, 25), c.add(0, 15, 0), -6);
        if (t < Timeline.STRIKE - 8) return new Shot(402, hp.add(way.scale(7 - (t - Timeline.DIVE - 30) * 0.4)).add(flank.scale(1.5)), hp, -14);
        if (t < Timeline.STRIKE + 12) return new Shot(403, c.add(flank.scale(52)).add(0, 4, 0), c, 4);
        double mid = c.y;
        if (t < Timeline.STRIKE + 52) { // ซูมดูร่างขาดครึ่ง
            double k = Scenes.smooth((t - Timeline.STRIKE - 12) / 36.0), z = 16 - 10.5 * k;
            return new Shot(404, orbit(c, base + 0.45 - k * 0.6, z, 1.4), new Vec3(c.x, mid + 1, c.z), (float) (-12 + 18 * k));
        }
        if (t < Timeline.LAND) { // ตัวเราย่อหันหลัง เห็นเป้าหมายขาดครึ่งด้านบน
            double k = (t - Timeline.STRIKE - 52) / 23.0;
            return new Shot(405, hp.add(dir.scale(6 + 2 * k)).add(flank.scale(2)).add(0, -0.6, 0), c.lerp(hp, 0.35), 8);
        }
        if (t < Timeline.LAND + 12) return new Shot(406, orbit(c, base + 1.2, 22, 2), c, -10);
        if (t < Timeline.LAND + 40) return new Shot(407, orbit(o, front + 0.2, 34 + (t - Timeline.LAND), 8), c, 5);
        double k = Scenes.smooth((t - Timeline.LAND - 40) / 60.0);
        return new Shot(408, orbit(o, front + 0.2 + k * 2.4, 60 + 160 * k, 20 + 100 * k), o.add(0, 20, 0), 0);
    }
}
