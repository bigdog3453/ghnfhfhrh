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

    public static final List<Module> ALL = List.of(
        toggle("Fullbright", () -> BigDog.fullbright, () -> BigDog.fullbright = !BigDog.fullbright),
        toggle("Custom Crosshair", () -> BigDog.crosshair, () -> BigDog.crosshair = !BigDog.crosshair),
        toggle("Damage Tint", () -> BigDog.tint, () -> BigDog.tint = !BigDog.tint),
        choice("Hit Particles", () -> BigDog.PARTICLE_NAMES[BigDog.particle], () -> BigDog.particle > 0,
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
                () -> BigDog.cape = (BigDog.cape + 1) % BigDog.CAPE_NAMES.length)
    );
}
