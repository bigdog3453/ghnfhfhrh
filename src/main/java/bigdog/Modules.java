package bigdog;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class Modules {
    public record Module(String name, Supplier<String> label, BooleanSupplier on, Runnable click) {}

    private static Module toggle(String name, BooleanSupplier on, Runnable click) {
        return new Module(name, () -> name, on, click);
    }

    private static Module choice(String name, Supplier<String> value, BooleanSupplier on, Runnable click) {
        return new Module(name, () -> name + ": " + value.get(), on, click);
    }

    private static final int[] ESP_COLOURS = {0x45E6FF, 0x39E879, 0xD87545, 0xFFD34E, 0xB45CFF, 0xFF5C9D, 0xFFFFFF};
    private static int nextColour(int current) {
        for (int i = 0; i < ESP_COLOURS.length; i++) if (ESP_COLOURS[i] == current) return ESP_COLOURS[(i + 1) % ESP_COLOURS.length];
        return ESP_COLOURS[0];
    }
    private static String colourName(int colour) {
        return switch (colour) {
            case 0x45E6FF -> "Cyan"; case 0x39E879 -> "Green"; case 0xD87545 -> "Copper";
            case 0xFFD34E -> "Gold"; case 0xB45CFF -> "Purple"; case 0xFF5C9D -> "Pink";
            default -> "White";
        };
    }

    public static final List<Module> ALL = List.of(
        toggle("Fullbright", () -> BigDog.fullbright, () -> BigDog.fullbright = !BigDog.fullbright),
        toggle("Custom Crosshair", () -> BigDog.crosshair, () -> BigDog.crosshair = !BigDog.crosshair),
        toggle("Damage Tint", () -> BigDog.tint, () -> BigDog.tint = !BigDog.tint),
        choice("Hit Effects", () -> BigDog.PARTICLE_NAMES[BigDog.particle], () -> BigDog.particle > 0,
                () -> BigDog.particle = (BigDog.particle + 1) % BigDog.PARTICLE_NAMES.length),
        toggle("Jump Circles", () -> BigDog.jumpCircles, () -> BigDog.jumpCircles = !BigDog.jumpCircles),
        choice("Swing Animation", () -> BigDog.SWING_NAMES[BigDog.swing], () -> BigDog.swing > 0,
                () -> BigDog.swing = (BigDog.swing + 1) % BigDog.SWING_NAMES.length),
        toggle("Old Blockhit", () -> BigDog.blockhit, () -> BigDog.blockhit = !BigDog.blockhit),
        choice("Sword Skin", () -> BigDog.WEAPON_NAMES[BigDog.weapon], () -> BigDog.weapon > 0,
                () -> BigDog.weapon = (BigDog.weapon + 1) % BigDog.WEAPON_NAMES.length),
        toggle("Halo", () -> BigDog.halo, () -> BigDog.halo = !BigDog.halo),
        toggle("Devil Horns", () -> BigDog.horns, () -> BigDog.horns = !BigDog.horns),
        choice("Wings", () -> BigDog.WING_NAMES[BigDog.wings], () -> BigDog.wings > 0,
                () -> BigDog.wings = (BigDog.wings + 1) % BigDog.WING_NAMES.length),
        choice("Cape", () -> BigDog.CAPE_NAMES[BigDog.cape], () -> BigDog.cape > 0,
                () -> BigDog.cape = (BigDog.cape + 1) % BigDog.CAPE_NAMES.length),
        choice("Floating Orbs", () -> Effects.RELIC_NAMES[Effects.relics], () -> Effects.relics > 0,
                () -> Effects.relics = (Effects.relics + 1) % Effects.RELIC_NAMES.length),
        toggle("Trails", () -> Effects.trails, () -> Effects.trails = !Effects.trails),
        choice("Hand Pose", () -> Effects.HAND_NAMES[Effects.hand], () -> Effects.hand > 0,
                () -> Effects.hand = (Effects.hand + 1) % Effects.HAND_NAMES.length),
        toggle("Zoom (hold C)", () -> Effects.zoom, () -> Effects.zoom = !Effects.zoom),
        choice("Custom FOV", () -> Effects.FOV_NAMES[Effects.fov], () -> Effects.fov > 0,
                () -> Effects.fov = (Effects.fov + 1) % Effects.FOV_NAMES.length),
        choice("Sky Colours", () -> Sky.THEME_NAMES[Sky.theme], () -> Sky.theme > 0,
                () -> Sky.theme = (Sky.theme + 1) % Sky.THEME_NAMES.length),
        choice("Sky", () -> Sky.SHADER_NAMES[Sky.shader], () -> Sky.shader > 0,
                () -> Sky.shader = (Sky.shader + 1) % Sky.SHADER_NAMES.length),
        choice("Motion Blur", () -> MotionBlur.NAMES[MotionBlur.level], () -> MotionBlur.level > 0,
                () -> MotionBlur.level = (MotionBlur.level + 1) % MotionBlur.NAMES.length),
        choice("Color Grading", () -> PostFx.GRADE_NAMES[PostFx.grade], () -> PostFx.grade > 0,
                () -> PostFx.grade = (PostFx.grade + 1) % PostFx.GRADE_NAMES.length),
        choice("Hand Aura", () -> PostFx.AURA_NAMES[PostFx.aura], () -> PostFx.aura > 0,
                () -> PostFx.aura = (PostFx.aura + 1) % PostFx.AURA_NAMES.length),
        choice("3D Hand", () -> BigDog.ARM_NAMES[BigDog.hand3d], () -> BigDog.hand3d > 0,
                () -> BigDog.hand3d = (BigDog.hand3d + 1) % BigDog.ARM_NAMES.length),
        choice("Custom Glint", () -> PostFx.GLINT_NAMES[PostFx.glint], () -> PostFx.glint > 0,
                () -> PostFx.glint = (PostFx.glint + 1) % PostFx.GLINT_NAMES.length),
        choice("Glint Speed", () -> PostFx.SPEED_NAMES[PostFx.speed], () -> PostFx.speed > 0,
                () -> PostFx.speed = (PostFx.speed + 1) % PostFx.SPEED_NAMES.length),
        choice("Glint Size", () -> PostFx.SIZE_NAMES[PostFx.size], () -> PostFx.size > 0,
                () -> PostFx.size = (PostFx.size + 1) % PostFx.SIZE_NAMES.length),
        toggle("Cosmetic Glow", () -> BigDog.cosmeticGlow, () -> BigDog.cosmeticGlow = !BigDog.cosmeticGlow),
        toggle("Cluster Highlight", () -> ClusterHighlight.on, () -> ClusterHighlight.on = !ClusterHighlight.on),
        toggle("Chunk Finder", () -> ChunkFinder.on, () -> ChunkFinder.on = !ChunkFinder.on),
        toggle("Block ESP", () -> EspFeatures.blockEsp, () -> EspFeatures.blockEsp = !EspFeatures.blockEsp),
        toggle("Storage ESP", () -> EspFeatures.storageEsp, () -> EspFeatures.storageEsp = !EspFeatures.storageEsp),
        toggle("Block Tracers", () -> EspFeatures.blockTracers, () -> EspFeatures.blockTracers = !EspFeatures.blockTracers),
        toggle("Storage Tracers", () -> EspFeatures.storageTracers, () -> EspFeatures.storageTracers = !EspFeatures.storageTracers),
        choice("Tracer Thickness", () -> (EspFeatures.tracerThickness / 10.0) + " blocks", () -> true,
                () -> EspFeatures.tracerThickness = EspFeatures.tracerThickness >= 10 ? 1 : EspFeatures.tracerThickness + 1),
        choice("ESP Distance", () -> EspFeatures.maxDistance + " blocks", () -> true,
                () -> EspFeatures.maxDistance = EspFeatures.maxDistance >= 256 ? 32 : EspFeatures.maxDistance + 32),
        choice("Block ESP Colour", () -> colourName(EspFeatures.blockColour), () -> true,
                () -> EspFeatures.blockColour = nextColour(EspFeatures.blockColour)),
        choice("Storage ESP Colour", () -> colourName(EspFeatures.storageColour), () -> true,
                () -> EspFeatures.storageColour = nextColour(EspFeatures.storageColour)),
        toggle("Freecam (K)", Freecam::isOn, () -> Freecam.toggle(net.minecraft.client.MinecraftClient.getInstance())),
        toggle("Free Look", Freecam::isFreeLookOn, () -> Freecam.toggleFreeLook(net.minecraft.client.MinecraftClient.getInstance()))
    );
}
