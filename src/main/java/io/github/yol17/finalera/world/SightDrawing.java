package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.block.SeabedBlock;
import io.github.yol17.finalera.entity.Stranded;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.Sights.Sight;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Dibuja en un chunk el pedazo que le toca de cada cosa de {@link Sights}. Todo sale de la semilla de la cosa: cada chunk llega a lo mismo sin mirar al de al lado. */
final class SightDrawing {
    private final WorldGenLevel level;
    private final Relief relief;
    private final int startX;
    private final int startZ;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    SightDrawing(WorldGenLevel level, Relief relief, int startX, int startZ) {
        this.level = level;
        this.relief = relief;
        this.startX = startX;
        this.startZ = startZ;
    }

    void draw(Sight sight) {
        switch (sight.kind()) {
            case STUMPS -> stumps(sight);
            case STRANDED -> stranded(sight);
            case MOUND -> mound(sight);
            case TARN -> tarn(sight);
            case SLIDE -> slide(sight);
            case SPLIT_TREE -> splitTree(sight);
            case LOG_PILE -> pile(sight);
            case BRIDGE -> bridge(sight);
            case BURN -> burn(sight);
            case PUDDLE -> puddle(sight);
            case ASHEN -> ashen(sight);
        }
    }

    // --- lo común ---

    private boolean in(int x, int z) {
        return x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16;
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    private void set(int x, int y, int z, BlockState state) {
        if (in(x, z)) {
            level.setBlock(pos.set(x, y, z), state, 2);
        }
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private int feet(int x, int z) {
        return relief.at(x, z).feet();
    }

    /** Saca las plantas y las capas que quedaron apoyadas ahí. */
    private void clear(int x, int y, int z, int tall) {
        for (int i = 0; i < tall; i++) {
            BlockState old = get(x, y + i, z);
            if (!old.isAir() && old.getFluidState().isEmpty()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    /** Un número fijo para cada bloque, de cero a uno. */
    private static double luck(Sight sight, int x, int z, int salt) {
        long mix = sight.seed() + x * 3129871L ^ z * 116129781L ^ salt * 7919L;
        mix = (mix ^ mix >>> 30) * 0xBF58476D1CE4E5B9L;
        mix = (mix ^ mix >>> 27) * 0x94D049BB133111EBL;
        return (mix >>> 40 & 0xFFFF) / 65536.0;
    }

    private interface Column {
        void at(int x, int z, double far);
    }

    /** Las columnas de este chunk que quedan a menos de esa distancia. */
    private void around(Sight sight, double reach, Column column) {
        int cx = sight.pos().getX();
        int cz = sight.pos().getZ();
        for (int x = Math.max(startX, (int) Math.floor(cx - reach)); x <= Math.min(startX + 15, (int) Math.ceil(cx + reach)); x++) {
            for (int z = Math.max(startZ, (int) Math.floor(cz - reach)); z <= Math.min(startZ + 15, (int) Math.ceil(cz + reach)); z++) {
                double far = Math.hypot(x - cx, z - cz);
                if (far <= reach) {
                    column.at(x, z, far);
                }
            }
        }
    }

    private interface Bark {
        BlockState at(int x, int y, int z, double along);
    }

    /** Un tronco derecho entre dos puntos. "along" va de cero a uno. */
    private void beam(Vec3 from, Vec3 to, double radius, Bark bark) {
        Vec3 way = to.subtract(from);
        double square = way.lengthSqr();
        int x0 = Math.max(startX, (int) Math.floor(Math.min(from.x, to.x) - radius));
        int x1 = Math.min(startX + 15, (int) Math.ceil(Math.max(from.x, to.x) + radius));
        int z0 = Math.max(startZ, (int) Math.floor(Math.min(from.z, to.z) - radius));
        int z1 = Math.min(startZ + 15, (int) Math.ceil(Math.max(from.z, to.z) + radius));
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = (int) Math.floor(Math.min(from.y, to.y) - radius); y <= Math.ceil(Math.max(from.y, to.y) + radius); y++) {
                    Vec3 point = new Vec3(x + 0.5, y + 0.5, z + 0.5);
                    double along = Math.clamp(point.subtract(from).dot(way) / square, 0.0, 1.0);
                    if (point.distanceToSqr(from.add(way.scale(along))) <= radius * radius) {
                        BlockState state = bark.at(x, y, z, along);
                        if (state != null) {
                            set(x, y, z, state);
                        }
                    }
                }
            }
        }
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static Direction.Axis axis(Vec3 way) {
        double x = Math.abs(way.x);
        double z = Math.abs(way.z);
        return Math.abs(way.y) > Math.max(x, z) ? Direction.Axis.Y : x > z ? Direction.Axis.X : Direction.Axis.Z;
    }

    private void animal(EntityType<? extends Mob> type, double x, double y, double z, float turn) {
        if (!in((int) Math.floor(x), (int) Math.floor(z))) {
            return;
        }
        Mob mob = type.create(level.getLevel());
        if (mob != null) {
            mob.moveTo(x, y, z, turn, 0.0F);
            if (level.noCollision(mob)) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, null);
                level.addFreshEntityWithPassengers(mob);
            }
        }
    }

    // --- la playa y el barral ---

    private void stumps(Sight sight) {
        Random random = sight.random();
        int many = 7 + random.nextInt(5);
        int fossil = random.nextInt(many);
        for (int i = 0; i < many; i++) {
            double angle = sight.turn() + i * 2.4;
            double far = 1.0 + 10.0 * Math.sqrt((i + 0.3) / many);
            int cx = sight.pos().getX() + (int) Math.round(Math.cos(angle) * far);
            int cz = sight.pos().getZ() + (int) Math.round(Math.sin(angle) * far);
            // Los más gruesos, huecos y llenos de barro, como los de Joggins.
            boolean wide = random.nextInt(3) > 0;
            int tall = 1 + random.nextInt(wide ? 4 : 3);
            Block bark = (random.nextInt(3) == 0 ? ModBlocks.SIGILLARIA_LOG : ModBlocks.LEPIDODENDRON_LOG).get();
            int from = wide ? -1 : 0;
            int ground = feet(cx, cz);
            for (int dx = from; dx <= 1; dx++) {
                for (int dz = from; dz <= 1; dz++) {
                    int x = cx + dx;
                    int z = cz + dz;
                    if (!in(x, z)) {
                        continue;
                    }
                    clear(x, feet(x, z), z, 2);
                    boolean heart = wide && dx == 0 && dz == 0;
                    boolean corner = wide && dx != 0 && dz != 0;
                    // El borde, roto parejo pero no igual.
                    int top = heart ? Math.max(0, tall - 2) : corner && tall > 1 && luck(sight, x, z, 1) < 0.5 ? tall - 2 : tall - (luck(sight, x, z, 2) < 0.35 ? 1 : 0);
                    for (int y = -3; y < top; y++) {
                        set(x, ground + y, z, heart ? y == -1 && i == fossil ? ModBlocks.FOSSIL_NODULE.get().defaultBlockState() : Blocks.MUD.defaultBlockState() : log(bark, Direction.Axis.Y));
                    }
                    if (heart && i == fossil) {
                        set(x, ground + top, z, ModBlocks.FOSSIL_NODULE.get());
                    }
                }
            }
            // Las raíces, a medio tapar.
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int size = 1 + random.nextInt(3);
                for (int out = 1; out <= size; out++) {
                    int x = cx + side.getStepX() * (out + (side.getAxisDirection() == Direction.AxisDirection.POSITIVE || wide ? 1 : 0));
                    int z = cz + side.getStepZ() * (out + (side.getAxisDirection() == Direction.AxisDirection.POSITIVE || wide ? 1 : 0));
                    if (in(x, z) && relief.at(x, z).water == 0) {
                        int y = feet(x, z) - (out == 1 && Math.abs(feet(x, z) - ground) < 2 ? 0 : 1);
                        clear(x, y + 1, z, 1);
                        set(x, y, z, log((bark == ModBlocks.SIGILLARIA_LOG.get() ? ModBlocks.SIGILLARIA_WOOD : ModBlocks.LEPIDODENDRON_WOOD).get(), side.getAxis()));
                    }
                }
            }
        }
    }

    private void stranded(Sight sight) {
        Random random = sight.random();
        int cx = sight.pos().getX();
        int cz = sight.pos().getZ();
        around(sight, 4.0, (x, z, far) -> {
            BlockState old = get(x, feet(x, z), z);
            if (old.getBlock() instanceof GroundLayerBlock || old.isSolid()) {
                clear(x, feet(x, z), z, 2);
            }
        });
        if (in(cx, cz)) {
            Stranded carcass = ModEntities.STRANDED.get().create(level.getLevel());
            if (carcass != null) {
                carcass.setKind(Stranded.Kind.values()[sight.form()]);
                carcass.moveTo(cx + 0.5, sight.pos().getY(), cz + 0.5, (float) Math.toDegrees(sight.turn()), 0.0F);
                level.addFreshEntity(carcass);
            }
        }
        int bugs = sight.form() == 1 ? 1 : 2 + random.nextInt(2) + sight.form() / 2;
        for (int i = 0; i < bugs; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double far = sight.form() == 2 ? 2.4 : 1.3;
            double x = cx + 0.5 + Math.cos(angle) * far;
            double z = cz + 0.5 + Math.sin(angle) * far;
            animal(random.nextInt(3) == 0 ? ModEntities.EOSCORPIUS.get() : ModEntities.EOPHRYNUS.get(), x, feet((int) Math.floor(x), (int) Math.floor(z)), z, (float) Math.toDegrees(angle) + 90.0F);
        }
    }

    // --- el mar ---

    private void mound(Sight sight) {
        double cos = Math.cos(sight.turn());
        double sin = Math.sin(sight.turn());
        around(sight, 17.0, (x, z, far) -> {
            double dx = x - sight.pos().getX();
            double dz = z - sight.pos().getZ();
            // Alargada, con la punta redonda y el borde irregular.
            double long_ = Math.hypot((dx * cos + dz * sin) / 16.5, (-dx * sin + dz * cos) / 10.5) + relief.noise(x, z, 6.0, 271) * 0.12;
            int foot = feet(x, z);
            int room = Relief.SEA - 3 - foot;
            int rise = Math.min(room, (int) Math.round(sight.size() * (1.0 - long_ * long_) * 1.15));
            if (rise < 0 || relief.at(x, z).coast > -40.0) {
                return;
            }
            for (int y = -1; y < rise; y++) {
                set(x, foot + y, z, luck(sight, x, z, y + 40) < 0.86 ? ModBlocks.FUSULINID_LIMESTONE.get() : Blocks.CALCITE);
            }
            // Lo que crecía antes ahí ya no tiene de dónde agarrarse.
            for (int y = rise; y < rise + 8 && foot + y < Relief.SEA; y++) {
                if (!get(x, foot + y, z).is(Blocks.WATER)) {
                    set(x, foot + y, z, Blocks.WATER);
                }
            }
            double roll = luck(sight, x, z, 3);
            if (roll < 0.74) {
                set(x, foot + rise, z, (roll < 0.62 ? ModBlocks.PHYLLOID_ALGAE : roll < 0.68 ? ModBlocks.BRYOZOAN : ModBlocks.BRACHIOPODS).get().defaultBlockState().setValue(SeabedBlock.WATERLOGGED, true));
            }
        });
    }

    // --- la cordillera ---

    private void tarn(Sight sight) {
        double radius = sight.size();
        int water = sight.pos().getY();
        around(sight, radius + 5.0, (x, z, far) -> {
            double edge = far + relief.noise(x, z, 5.0, 272) * 1.1 * Math.min(1.0, far / 3.0);
            int foot = feet(x, z);
            if (edge < radius) {
                double deep = 1.0 + (radius * 0.55) * (1.0 - edge * edge / (radius * radius));
                int bottom = water - (int) Math.round(Math.min(5.0, deep));
                for (int y = water; y < foot + 3; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                for (int y = bottom; y < water; y++) {
                    set(x, y, z, Blocks.WATER);
                }
                double roll = luck(sight, x, z, 1);
                for (int y = bottom - 3; y < bottom; y++) {
                    set(x, y, z, y < bottom - 1 ? Blocks.STONE : roll < 0.45 ? Blocks.GRAVEL : roll < 0.7 ? Blocks.CLAY : roll < 0.85 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE);
                }
                return;
            }
            // La orilla baja de a poco: nada de paredes alrededor.
            int most = water + 1 + (int) Math.floor((edge - radius) * 1.7);
            int top = Math.min(foot, Math.max(most, water));
            if (top < foot) {
                for (int y = top; y < foot + 3; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                for (int y = top - 3; y < top; y++) {
                    set(x, y, z, BasinRocks.folded(x, y, z, relief.at(x, z).spine));
                }
            }
            if (edge < radius + 2.6 && top >= water) {
                for (int y = Math.min(top, water) - 3; y < top - 1; y++) {
                    if (!get(x, y, z).isSolid()) {
                        set(x, y, z, Blocks.STONE);
                    }
                }
                double roll = luck(sight, x, z, 2);
                clear(x, top, z, 2);
                set(x, top - 1, z, roll < 0.55 ? Blocks.MOSS_BLOCK : roll < 0.75 ? Blocks.GRAVEL : roll < 0.9 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE);
                if (roll < 0.2) {
                    set(x, top, z, roll < 0.1 ? ModBlocks.CLUBMOSS.get() : Blocks.MOSS_CARPET);
                }
            }
        });
        Random random = sight.random();
        if (random.nextInt(100) < 62) {
            boolean dry = relief.isDry();
            for (int i = 0; i < 3 + random.nextInt(3); i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                animal(dry ? ModEntities.GNATHORHIZA.get() : random.nextInt(3) == 0 ? ModEntities.RHABDODERMA.get() : ModEntities.ELONICHTHYS.get(), sight.pos().getX() + 0.5 + Math.cos(angle) * radius * 0.3, water - 1.4,
                        sight.pos().getZ() + 0.5 + Math.sin(angle) * radius * 0.3, (float) Math.toDegrees(angle));
            }
        }
    }

    private static Block ore(Sight sight) {
        return switch (sight.form() == 4 ? (int) (sight.seed() >>> 7 & 3) : sight.form()) {
            case 0 -> ModBlocks.ANTHRACITE_ORE.get();
            case 1 -> ModBlocks.PYRITE_ORE.get();
            case 2 -> Blocks.IRON_ORE;
            default -> Blocks.COPPER_ORE;
        };
    }

    private void slide(Sight sight) {
        double cos = Math.cos(sight.turn());
        double sin = Math.sin(sight.turn());
        int base = sight.pos().getY();
        Block ore = ore(sight);
        around(sight, 25.0, (x, z, far) -> {
            double up = (x - sight.pos().getX()) * cos + (z - sight.pos().getZ()) * sin;
            double side = -(x - sight.pos().getX()) * sin + (z - sight.pos().getZ()) * cos;
            double rough = relief.noise(x, z, 5.0, 273);
            int foot = feet(x, z);
            if (relief.at(x, z).water > 0) {
                return;
            }
            if (up > 1.0 && up < 17.0) {
                // La marca de donde se desprendió: piedra limpia, sin tierra ni plantas.
                double across = Math.abs(side) / (6.5 + rough);
                int cut = (int) Math.round(4.2 * (1.0 - across * across) * Math.sin(Math.PI * (up - 1.0) / 16.0));
                if (across < 1.0) {
                    for (int y = foot - cut; y < foot + 3; y++) {
                        set(x, y, z, Blocks.AIR);
                    }
                    for (int y = foot - cut - 5; y < foot - cut; y++) {
                        // La veta cruza en diagonal, del ancho de un brazo.
                        double seam = Math.abs((y - base) * 0.8 - 4.5 - side * 0.55 - rough);
                        // Al lado, piedra lisa: así la veta se distingue de las capas oscuras.
                        set(x, y, z, seam < 1.1 && luck(sight, x * 3 + y, z, 5) < 0.7 ? ore.defaultBlockState() : seam < 2.7 ? Blocks.STONE.defaultBlockState() : BasinRocks.folded(x, y, z, relief.at(x, z).spine));
                    }
                }
            } else if (up <= 1.0 && up > -19.0) {
                // Lo que cayó: un abanico que se abre ladera abajo, con las piedras grandes más lejos.
                double across = Math.abs(side) / (5.0 - up * 0.42 + rough * 1.5);
                if (across > 1.0) {
                    return;
                }
                clear(x, foot, z, 2);
                if (sight.form() == 4 && up > -7.0 && Math.abs(side) < 2.6) {
                    // Delante de la boca quedó despejado: desde abajo se ve el agujero.
                    set(x, foot - 1, z, Blocks.GRAVEL);
                    return;
                }
                int thick = (int) Math.round((2.6 + up * 0.08) * (1.0 - across * across) + rough * 0.8);
                for (int y = -1; y < thick; y++) {
                    double roll = luck(sight, x, z, y + 60);
                    set(x, foot + y, z, roll < 0.03 ? ore : roll < 0.36 ? Blocks.COBBLESTONE : roll < 0.58 ? Blocks.GRAVEL : roll < 0.8 ? Blocks.ANDESITE : Blocks.TUFF);
                }
            }
        });
        Random random = sight.random();
        for (int i = 0; i < 5; i++) {
            double down = 6.0 + random.nextDouble() * 12.0;
            double side = (random.nextDouble() - 0.5) * (6.0 + down * 0.7);
            int x = sight.pos().getX() + (int) Math.round(-cos * down - sin * side);
            int z = sight.pos().getZ() + (int) Math.round(-sin * down + cos * side);
            double size = 1.1 + random.nextDouble() * 0.9;
            if (relief.at(x, z).water == 0 && (sight.form() != 4 || Math.abs(side) > 4.5)) {
                Vec3 middle = new Vec3(x + 0.5, feet(x, z) + 0.6, z + 0.5);
                beam(middle, middle.add(0.3, 0.3, 0.2), size, (bx, by, bz, along) -> (luck(sight, bx, bz, by) < 0.25 ? Blocks.TUFF : Blocks.ANDESITE).defaultBlockState());
            }
        }
        if (sight.form() == 4) {
            grotto(sight, cos, sin, base, ore);
        }
    }

    /** La entrada que destapó el derrumbe: un pasillo corto hasta una sala con mineral en las paredes. */
    private void grotto(Sight sight, double cos, double sin, int base, Block ore) {
        int floor = base + 1;
        Vec3 heart = new Vec3(sight.pos().getX() + 0.5 + cos * 23.0, floor + 1.5, sight.pos().getZ() + 0.5 + sin * 23.0);
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                double up = (x - sight.pos().getX()) * cos + (z - sight.pos().getZ()) * sin;
                double side = -(x - sight.pos().getX()) * sin + (z - sight.pos().getZ()) * cos + Math.sin(up * 0.35) * 1.2;
                double far = Math.hypot(x + 0.5 - heart.x, z + 0.5 - heart.z);
                // La boca es más ancha y más alta que el pasillo.
                double wide = up < 13.0 ? 2.6 : 1.9;
                if (up > 0.0 && up < 22.0 && Math.abs(side) < wide + 1.0) {
                    for (int y = floor - 1; y < floor + 6; y++) {
                        boolean open = y >= floor && y < floor + (up < 13.0 ? 4 : 3) - (Math.abs(side) > wide - 0.8 ? 1 : 0) && Math.abs(side) < wide;
                        if (open) {
                            set(x, y, z, Blocks.AIR);
                        } else if (y < feet(x, z) - 1 && !get(x, y, z).isSolid() && up > 8.0) {
                            set(x, y, z, BasinRocks.folded(x, y, z, relief.at(x, z).spine));
                        }
                    }
                }
                if (far < 7.5) {
                    for (int y = floor - 3; y < floor + 8; y++) {
                        double shell = Math.sqrt(far * far / 27.0 + Math.pow((y - floor - 1.5) / 3.8, 2.0)) + relief.noise(x, z + y * 3, 4.0, 274) * 0.12;
                        if (y >= floor && shell < 1.0) {
                            set(x, y, z, Blocks.AIR);
                        } else if (shell < 1.45 && y < feet(x, z) - 2 && !(up < 20.0 && Math.abs(side) < 1.9 && y >= floor && y < floor + 3)) {
                            set(x, y, z, luck(sight, x * 3 + y, z, 6) < 0.16 ? ore.defaultBlockState() : BasinRocks.folded(x, y, z, relief.at(x, z).spine));
                        }
                    }
                }
            }
        }
    }

    private void splitTree(Sight sight) {
        Random random = sight.random();
        Vec3 foot = Vec3.atBottomCenterOf(sight.pos());
        Vec3 out = new Vec3(Math.cos(sight.turn()), 0.0, Math.sin(sight.turn()));
        Block wood = ModBlocks.CORDAITES_LOG.get();
        Block burnt = ModBlocks.CHARRED_LOG.get();
        around(sight, 6.0, (x, z, far) -> {
            if (far + relief.noise(x, z, 4.0, 275) * 2.0 < 4.5) {
                clear(x, feet(x, z), z, 2);
                set(x, feet(x, z) - 1, z, luck(sight, x, z, 1) < 0.45 ? ModBlocks.ASH.get() : Blocks.COARSE_DIRT);
            }
        });
        // El pie, entero; desde ahí el rayo lo abrió en dos.
        beam(foot.add(0.0, -3.0, 0.0), foot.add(0.0, 12.0, 0.0), 2.3, (x, y, z, along) -> log(luck(sight, x, z, y / 3 + 9) < 0.2 ? burnt : wood, Direction.Axis.Y));
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 0.4 + 0.3;
            Vec3 root = foot.add(Math.cos(angle) * 4.4, -1.4, Math.sin(angle) * 4.4);
            beam(foot.add(0.0, 1.4, 0.0), root, 0.75, (x, y, z, along) -> log(ModBlocks.CORDAITES_WOOD.get(), Direction.Axis.Y));
        }
        for (int half = -1; half <= 1; half += 2) {
            double tall = half > 0 ? 44.0 : 29.0;
            double lean = half > 0 ? 8.0 : 9.0;
            Vec3 start = foot.add(out.scale(half * 0.9)).add(0.0, 11.0, 0.0);
            Vec3 knee = foot.add(out.scale(half * (1.5 + lean * 0.4))).add(0.0, 11.0 + (tall - 11.0) * 0.5, 0.0);
            Vec3 tip = foot.add(out.scale(half * (1.5 + lean))).add(0.0, tall, 0.0);
            Vec3 inner = out.scale(-half);
            Bark bark = (x, y, z, along) -> {
                // La cara de adentro quedó carbonizada.
                double depth = (x + 0.5 - foot.x) * inner.x + (z + 0.5 - foot.z) * inner.z + 1.6 + lean * Math.max(0.0, (y - foot.y - 11.0) / (tall - 11.0)) * 0.95;
                return log(depth > 0.35 ? burnt : wood, Direction.Axis.Y);
            };
            beam(start, knee, 1.6, bark);
            beam(knee, tip, 1.2, bark);
            // Ramas: las del lado más alto todavía tienen hojas.
            int many = half > 0 ? 9 : 4;
            for (int i = 0; i < many; i++) {
                double at = 0.35 + 0.65 * i / (many - 1.0);
                Vec3 from = at < 0.5 ? start.lerp(knee, at * 2.0) : knee.lerp(tip, at * 2.0 - 1.0);
                double angle = sight.turn() + (half > 0 ? 0.0 : Math.PI) + (random.nextDouble() - 0.5) * 3.4;
                double size = 3.0 + random.nextDouble() * 2.5;
                Vec3 end = from.add(Math.cos(angle) * size, 1.0 + random.nextDouble() * 2.0, Math.sin(angle) * size);
                if (half > 0) {
                    beam(end.add(0.0, 0.3, 0.0), end.add(Math.cos(angle) * 1.2, 0.6, Math.sin(angle) * 1.2), 2.1, (x, y, z, along) -> luck(sight, x * 5 + y, z, 7) < 0.72
                            ? ModBlocks.CORDAITES_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : null);
                }
                BlockState branch = log(half > 0 ? wood : burnt, axis(end.subtract(from)));
                beam(from, end, 0.6, (x, y, z, along) -> branch);
            }
        }
        // Un pedazo que saltó, y el vidrio que dejó el rayo al entrar en la tierra.
        double side = sight.turn() + Math.PI * 0.5;
        int px = sight.pos().getX() + (int) Math.round(Math.cos(side) * 7.0);
        int pz = sight.pos().getZ() + (int) Math.round(Math.sin(side) * 7.0);
        Direction.Axis lying = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
        for (int i = -2; i <= 2; i++) {
            int x = px + (lying == Direction.Axis.X ? i : 0);
            int z = pz + (lying == Direction.Axis.Z ? i : 0);
            if (relief.at(x, z).water == 0) {
                set(x, feet(x, z), z, log(burnt, lying));
            }
        }
        int gx = sight.pos().getX() - (int) Math.round(Math.cos(side) * 3.4);
        int gz = sight.pos().getZ() - (int) Math.round(Math.sin(side) * 3.4);
        if (in(gx, gz)) {
            clear(gx, feet(gx, gz), gz, 2);
            set(gx, feet(gx, gz) - 1, gz, Blocks.COARSE_DIRT);
            set(gx, feet(gx, gz), gz, ModBlocks.FULGURITE.get());
        }
    }

    // --- la selva y la llanura ---

    /** Troncos en capas cruzadas: entre uno y otro quedan pasillos de dos por dos. */
    private void pile(Sight sight) {
        Random random = sight.random();
        boolean turned = sight.turn() > 1.0;
        int cx = sight.pos().getX();
        int cz = sight.pos().getZ();
        int base = sight.pos().getY();
        int[] rows = {-7, -3, 1, 5};
        for (int layer = 0; layer < 3; layer++) {
            for (int row = 0; row < 4; row++) {
                // Arriba quedan menos: la montaña termina en punta.
                if (layer == 2 && (row == 0 || row == 3)) {
                    continue;
                }
                boolean alongX = (layer % 2 == 0) != turned;
                int from = -(layer == 2 ? 5 : 7) - random.nextInt(4);
                int to = (layer == 2 ? 5 : 7) + random.nextInt(4);
                int off = rows[row] + (layer == 2 ? random.nextInt(2) : 0);
                int kind = random.nextInt(7);
                Block bark = (relief.isDry() && kind < 3 ? ModBlocks.WALCHIA_LOG : kind < 3 ? ModBlocks.LEPIDODENDRON_LOG : kind < 5 ? ModBlocks.SIGILLARIA_LOG : ModBlocks.CORDAITES_LOG).get();
                int y = base + layer * 2;
                for (int i = from; i <= to; i++) {
                    for (int wide = 0; wide < 2; wide++) {
                        int x = cx + (alongX ? i : off + wide);
                        int z = cz + (alongX ? off + wide : i);
                        if (!in(x, z)) {
                            continue;
                        }
                        for (int tall = 0; tall < 2; tall++) {
                            // Las puntas están rotas.
                            if ((i == from || i == to) && luck(sight, x * 3 + tall, z, layer) < 0.45) {
                                continue;
                            }
                            set(x, y + tall, z, log(bark, alongX ? Direction.Axis.X : Direction.Axis.Z));
                        }
                        if (layer == 0) {
                            for (int down = y - 1; down >= feet(x, z); down--) {
                                set(x, down, z, log(bark, alongX ? Direction.Axis.X : Direction.Axis.Z));
                            }
                        }
                        if (get(x, y + 2, z).isAir() && get(x, y + 1, z).isSolid()) {
                            double roll = luck(sight, x, z, layer + 20);
                            if (roll < 0.34) {
                                set(x, y + 2, z, Blocks.MOSS_CARPET);
                            }
                        }
                    }
                }
            }
        }
        // Dos o tres que quedaron clavados de punta.
        for (int i = 0; i < 2 + random.nextInt(2); i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            Vec3 from = new Vec3(cx + 0.5 - Math.cos(angle) * 2.0, base + 4.0, cz + 0.5 - Math.sin(angle) * 2.0);
            Vec3 to = new Vec3(cx + 0.5 + Math.cos(angle) * 9.0, base + 9.0 + random.nextInt(4), cz + 0.5 + Math.sin(angle) * 9.0);
            beam(from, to, 0.95, (x, y, z, along) -> y < base + 6 && get(x, y, z).isSolid() ? null : ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState());
        }
        // Los pasillos de abajo, libres, y los que viven ahí.
        for (int lane : new int[] {-5, -1, 3}) {
            for (int i = -9; i <= 9; i++) {
                for (int wide = 0; wide < 2; wide++) {
                    int x = cx + (turned ? lane + wide : i);
                    int z = cz + (turned ? i : lane + wide);
                    if (in(x, z)) {
                        clear(x, feet(x, z), z, base + 2 - feet(x, z));
                    }
                }
            }
        }
        int bugs = 2 + random.nextInt(3);
        for (int i = 0; i < bugs; i++) {
            int lane = -5 + random.nextInt(3) * 4;
            int at = random.nextInt(9) - 4;
            int x = cx + (turned ? lane : at);
            int z = cz + (turned ? at : lane);
            int roll = random.nextInt(4);
            animal(roll == 0 ? ModEntities.EOSCORPIUS.get() : roll < 3 ? ModEntities.EOPHRYNUS.get() : relief.isDry() ? ModEntities.ARTHROLYCOSA.get() : ModEntities.ACANTHERPESTES.get(), x + 1.0, feet(x, z) + 0.01, z + 1.0, random.nextFloat() * 360.0F);
        }
    }

    private void bridge(Sight sight) {
        Random random = sight.random();
        double cos = Math.cos(sight.turn());
        double sin = Math.sin(sight.turn());
        int top = sight.pos().getY();
        double end = sight.size() + 3.5;
        boolean scale = random.nextInt(2) == 0;
        // En diagonal se verían las puntas cortadas de cada tronco: ahí va corteza por todos lados.
        boolean straight = Math.abs(cos * sin) < 0.05;
        Block bark = (straight ? scale ? ModBlocks.LEPIDODENDRON_LOG : ModBlocks.SIGILLARIA_LOG : scale ? ModBlocks.LEPIDODENDRON_WOOD : ModBlocks.SIGILLARIA_WOOD).get();
        Block wood = (scale ? ModBlocks.LEPIDODENDRON_WOOD : ModBlocks.SIGILLARIA_WOOD).get();
        Direction.Axis axis = Math.abs(cos) > Math.abs(sin) ? Direction.Axis.X : Direction.Axis.Z;
        around(sight, end + 4.5, (x, z, far) -> {
            double along = (x - sight.pos().getX()) * cos + (z - sight.pos().getZ()) * sin;
            double side = Math.abs(-(x - sight.pos().getX()) * sin + (z - sight.pos().getZ()) * cos);
            int foot = feet(x, z);
            boolean dry = relief.at(x, z).water == 0;
            if (Math.abs(along) <= end && side < 2.6) {
                // Redondo por abajo y plano arriba, para cruzar caminando.
                clear(x, top + 1, z, 5);
                int high = side < 1.6 ? top : top - 1;
                int low = side < 1.6 ? top - 3 : top - 2;
                for (int y = low; y <= high; y++) {
                    set(x, y, z, log(bark, axis));
                }
                if (side >= 1.6) {
                    clear(x, top, z, 1);
                }
                for (int y = foot; y < low && dry; y++) {
                    set(x, y, z, log(bark, axis));
                }
                if (luck(sight, x, z, 1) < (side >= 1.6 ? 0.5 : 0.16)) {
                    set(x, high + 1, z, Blocks.MOSS_CARPET);
                }
            } else if (Math.abs(along) > end && Math.abs(along) < end + 4.2 && side < 2.2 && dry) {
                // Una bajada de tierra hasta la orilla; si la orilla sube, se la rebaja igual.
                int down = (int) Math.ceil(Math.abs(along) - end);
                for (int y = foot; y < top + 1 - down; y++) {
                    set(x, y, z, Blocks.ROOTED_DIRT);
                }
                for (int y = top + 1 + down; y < foot + 2; y++) {
                    set(x, y, z, Blocks.AIR);
                }
            }
        });
        // De un lado, las raíces que se arrancaron al caer: un abanico a los costados, que deja libre el paso.
        Vec3 middle = new Vec3(sight.pos().getX() + 0.5 + cos * (end - 0.5), top - 0.5, sight.pos().getZ() + 0.5 + sin * (end - 0.5));
        for (int half = -1; half <= 1; half += 2) {
            for (int i = 0; i < 4; i++) {
                double angle = -0.5 + i * 0.5 + random.nextDouble() * 0.2;
                double size = 3.4 + random.nextDouble() * 1.6;
                Vec3 out = new Vec3(-sin * half, 0.0, cos * half);
                beam(middle.add(out.scale(2.2)), middle.add(out.scale(2.0 + Math.cos(angle) * size)).add(0.0, Math.sin(angle) * size, 0.0), 0.62, (x, y, z, along) -> {
                    double side = Math.abs(-(x - sight.pos().getX()) * sin + (z - sight.pos().getZ()) * cos);
                    return side < 2.0 ? null : log(wood, Direction.Axis.Y);
                });
            }
        }
    }

    private void burn(Sight sight) {
        around(sight, 15.0, (x, z, far) -> {
            double edge = far + relief.noise(x, z, 7.0, 276) * 3.0;
            if (edge > 13.0 || relief.at(x, z).water > 0) {
                return;
            }
            int foot = feet(x, z);
            clear(x, foot, z, 2);
            double patch = relief.noise(x, z, 9.0, 277) + (luck(sight, x, z, 1) - 0.5) * 0.14;
            boolean fresh = patch > 0.08;
            set(x, foot - 1, z, fresh ? Blocks.MOSS_BLOCK : patch > -0.3 ? ModBlocks.ASH.get() : Blocks.COARSE_DIRT);
            double roll = luck(sight, x, z, 2);
            if (fresh && roll < 0.55) {
                // Lo primero que vuelve.
                set(x, foot, z, roll < 0.24 ? ModBlocks.CLUBMOSS.get() : roll < 0.4 ? Blocks.FERN : Blocks.MOSS_CARPET);
            } else if (!fresh && roll < 0.12) {
                set(x, foot, z, roll < 0.05 ? Blocks.FERN.defaultBlockState() : ModBlocks.ASH_LAYER.get().defaultBlockState().setValue(GroundLayerBlock.LAYERS, 2));
                if (roll < 0.05) {
                    set(x, foot - 1, z, Blocks.COARSE_DIRT);
                }
            }
        });
        Random random = sight.random();
        for (int i = 0; i < 8; i++) {
            double angle = i * 2.4 + random.nextDouble();
            double far = 3.0 + random.nextDouble() * 8.5;
            int x = sight.pos().getX() + (int) Math.round(Math.cos(angle) * far);
            int z = sight.pos().getZ() + (int) Math.round(Math.sin(angle) * far);
            int tall = random.nextInt(3) == 0 ? 7 + random.nextInt(6) : 1 + random.nextInt(4);
            int thick = tall > 6 ? 2 : 1;
            for (int dx = 0; dx < thick; dx++) {
                for (int dz = 0; dz < thick; dz++) {
                    for (int y = Math.min(feet(x, z), feet(x + dx, z + dz)) - 1; y < feet(x, z) + tall - (dx + dz) * 2; y++) {
                        set(x + dx, y, z + dz, log(ModBlocks.CHARRED_LOG.get(), Direction.Axis.Y));
                    }
                }
            }
        }
    }

    // --- la llanura que se seca ---

    private void puddle(Sight sight) {
        int water = sight.pos().getY();
        around(sight, 11.0, (x, z, far) -> {
            double edge = far + relief.noise(x, z, 5.0, 278) * 1.2 * Math.min(1.0, far / 2.0);
            int foot = feet(x, z);
            if (edge > 10.6 || relief.at(x, z).water > 0) {
                return;
            }
            // Baja en escalones hasta el agua: se ve hasta dónde llegaba antes.
            int top = Math.min(foot, edge < 6.4 ? water : water + 1);
            for (int y = top; y < foot + 2; y++) {
                if (!get(x, y, z).isAir()) {
                    set(x, y, z, Blocks.AIR);
                }
            }
            if (edge < 4.6) {
                set(x, water - 3, z, Blocks.MUD);
                set(x, water - 2, z, Blocks.MUD);
                set(x, water - 1, z, edge < 4.2 ? Blocks.WATER : Blocks.MUD);
                return;
            }
            boolean wet = edge < 6.6;
            set(x, top - 1, z, wet ? Blocks.MUD : ModBlocks.CRACKED_MUD.get());
            set(x, top - 2, z, wet ? Blocks.MUD : Blocks.PACKED_MUD);
        });
        Random random = sight.random();
        for (int i = 0; i < 2 + random.nextInt(2); i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            int x = sight.pos().getX() + (int) Math.round(Math.cos(angle) * 8.4);
            int z = sight.pos().getZ() + (int) Math.round(Math.sin(angle) * 8.4);
            for (int y = water + 2; y >= water - 1 && in(x, z); y--) {
                if (get(x, y, z).is(ModBlocks.CRACKED_MUD.get())) {
                    set(x, y, z, ModBlocks.LUNGFISH_BURROW.get());
                    break;
                }
            }
        }
        int many = 7 + random.nextInt(4);
        for (int i = 0; i < many; i++) {
            boolean swims = random.nextInt(5) < 3;
            double angle = i * 2.4;
            double far = swims ? random.nextDouble() * 2.8 : 5.0 + random.nextDouble();
            animal(swims ? ModEntities.DIPLOCAULUS.get() : ModEntities.ACTIOBATES.get(), sight.pos().getX() + 0.5 + Math.cos(angle) * far, water + (swims ? -0.95 : 0.02), sight.pos().getZ() + 0.5 + Math.sin(angle) * far, random.nextFloat() * 360.0F);
        }
    }

    /** Como el de Wuda, en China: la ceniza cayó en unos días y los árboles quedaron parados adentro. */
    private void ashen(Sight sight) {
        around(sight, 30.0, (x, z, far) -> {
            double edge = far + relief.noise(x, z, 11.0, 279) * 4.0;
            if (edge > 27.0 || relief.at(x, z).water > 0 || edge > 24.0 && luck(sight, x, z, 1) < (edge - 24.0) / 3.0) {
                return;
            }
            int foot = feet(x, z);
            clear(x, foot, z, 3);
            for (int y = 1; y <= 3; y++) {
                set(x, foot - y, z, y == 3 && luck(sight, x, z, 2) < 0.3 ? ModBlocks.FERN_SHALE.get() : ModBlocks.ASH.get());
            }
            double drift = relief.noise(x, z, 8.0, 280) + relief.noise(x, z, 3.0, 281) * 0.3;
            int layers = (int) Math.round(2.0 + drift * 5.0);
            if (layers > 0 && edge < 24.0) {
                set(x, foot, z, ModBlocks.ASH_LAYER.get().defaultBlockState().setValue(GroundLayerBlock.LAYERS, Math.min(7, layers)));
            }
        });
        Random random = sight.random();
        int many = 17;
        for (int i = 0; i < many; i++) {
            double angle = sight.turn() + i * 2.4;
            double far = 3.0 + 20.0 * Math.sqrt((i + 0.5) / many);
            int x = sight.pos().getX() + (int) Math.round(Math.cos(angle) * far);
            int z = sight.pos().getZ() + (int) Math.round(Math.sin(angle) * far);
            int tall = 4 + random.nextInt(9);
            boolean wide = random.nextInt(3) == 0;
            int ground = feet(x, z);
            for (int dx = 0; dx <= (wide ? 1 : 0); dx++) {
                for (int dz = 0; dz <= (wide ? 1 : 0); dz++) {
                    int top = ground + tall - (dx + dz);
                    for (int y = Math.min(ground, feet(x + dx, z + dz)) - 3; y < top; y++) {
                        set(x + dx, y, z + dz, log(ModBlocks.ASHEN_LOG.get(), Direction.Axis.Y));
                    }
                    set(x + dx, top, z + dz, ModBlocks.ASH_LAYER.get().defaultBlockState().setValue(GroundLayerBlock.LAYERS, 2));
                }
            }
            // La ceniza se amontonó contra cada tronco.
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int nx = x + side.getStepX() * (wide && side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 2 : 1);
                int nz = z + side.getStepZ() * (wide && side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 2 : 1);
                if (random.nextInt(3) > 0 && in(nx, nz) && get(nx, feet(nx, nz) - 1, nz).is(ModBlocks.ASH.get())) {
                    set(nx, feet(nx, nz), nz, ModBlocks.ASH_LAYER.get().defaultBlockState().setValue(GroundLayerBlock.LAYERS, 7));
                }
            }
            if (tall > 8 && random.nextBoolean()) {
                double way = random.nextDouble() * Math.PI * 2.0;
                Vec3 from = new Vec3(x + 0.5, ground + tall - 2.0, z + 0.5);
                Vec3 to = from.add(Math.cos(way) * 2.6, 1.4, Math.sin(way) * 2.6);
                beam(from, to, 0.6, (bx, by, bz, along) -> log(ModBlocks.ASHEN_LOG.get(), axis(to.subtract(from))));
            }
        }
        // Lo que quedó adentro, tal cual estaba.
        for (int i = 0; i < 5; i++) {
            double angle = i * 1.26 + random.nextDouble();
            double far = 4.0 + random.nextDouble() * 15.0;
            int x = sight.pos().getX() + (int) Math.round(Math.cos(angle) * far);
            int z = sight.pos().getZ() + (int) Math.round(Math.sin(angle) * far);
            if (in(x, z) && get(x, feet(x, z) - 1, z).is(ModBlocks.ASH.get())) {
                clear(x, feet(x, z), z, 1);
                set(x, feet(x, z) - 1, z, ModBlocks.FOSSIL_NODULE.get());
            }
        }
    }

    // --- lo chico, suelto por todos lados ---

    /** Va en el orden de las columnas; lo que no entra porque hay algo, no va. */
    void scatter(net.minecraft.util.RandomSource random, java.util.List<Sight> near, java.util.function.BiPredicate<Integer, Integer> field) {
        for (int i = 0; i < 2; i++) {
            int x = startX + random.nextInt(16);
            int z = startZ + random.nextInt(16);
            Spot spot = relief.at(x, z);
            if (random.nextInt(18) == 0 && spot.water == 0 && spot.beach > 0.8 && spot.coast > 8.0 && !field.test(x, z) && !Sights.isBusy(near, x, z)) {
                BlockState ground = get(x, spot.feet() - 1, z);
                if ((ground.is(Blocks.SAND) || ground.is(ModBlocks.RIPPLED_SAND.get())) && get(x, spot.feet(), z).canBeReplaced()) {
                    set(x, spot.feet(), z, ModBlocks.FULGURITE.get());
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = startX + random.nextInt(16);
            int z = startZ + random.nextInt(16);
            Spot spot = relief.at(x, z);
            double high = Relief.fade(126.0, 142.0, spot.height) * (1.0 - Relief.fade(168.0, 190.0, spot.height));
            // En los lugares reparados; las cumbres quedan peladas.
            if (random.nextDouble() < high * 0.75 && spot.base > 100.0 && relief.noise(x, z, 46.0, 282) > -0.1 && spot.water == 0 && spot.river > 3.0 && !spot.boulder && spot.scree < 0.4 && spot.slope < 1.3
                    && !field.test(x, z) && !Sights.isBusy(near, x, z)) {
                bent(random, x, spot.feet(), z);
            }
        }
        if (!relief.isDry()) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            int x = startX + random.nextInt(16);
            int z = startZ + random.nextInt(16);
            Spot spot = relief.at(x, z);
            if (spot.water > 0 || spot.base > 70.0 || spot.beach > 0.1 || spot.river < 4.0 || field.test(x, z) || Sights.isBusy(near, x, z) || !isDryMud(x, spot.feet() - 1, z)) {
                continue;
            }
            int roll = random.nextInt(20);
            if (roll < 9) {
                root(random, x, z);
            } else if (roll < 12 && get(x, spot.feet(), z).canBeReplaced()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (in(x + dx, z + dz) && get(x + dx, feet(x + dx, z + dz), z + dz).getBlock() instanceof GroundLayerBlock) {
                            clear(x + dx, feet(x + dx, z + dz), z + dz, 1);
                        }
                    }
                }
                clear(x, spot.feet(), z, 1);
                set(x, spot.feet() - 1, z, ModBlocks.LUNGFISH_BURROW.get());
            }
        }
        // Las matas secas van juntas.
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                Spot spot = relief.at(x, z);
                if (relief.noise(x, z, 7.0, 283) > 0.38 && random.nextInt(3) == 0 && spot.water == 0 && spot.base < 70.0 && spot.beach < 0.1 && isDryMud(x, spot.feet() - 1, z) && !field.test(x, z) && !Sights.isBusy(near, x, z)) {
                    BlockState old = get(x, spot.feet(), z);
                    if (old.isAir() || old.getBlock() instanceof GroundLayerBlock) {
                        set(x, spot.feet(), z, random.nextInt(4) == 0 ? Blocks.DEAD_BUSH : ModBlocks.DRY_FERN.get());
                    }
                }
            }
        }
    }

    private boolean isDryMud(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state.is(ModBlocks.CRACKED_MUD.get()) || state.is(Blocks.PACKED_MUD);
    }

    /** Una raíz que quedó al aire cuando se fue el barro. */
    private void root(net.minecraft.util.RandomSource random, int x, int z) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double px = x + 0.5;
        double pz = z + 0.5;
        int size = 5 + random.nextInt(8);
        for (int i = 0; i < size; i++) {
            int bx = (int) Math.floor(px);
            int bz = (int) Math.floor(pz);
            if (in(bx, bz) && relief.at(bx, bz).water == 0) {
                // El medio asoma; las puntas vuelven a meterse en el suelo.
                int y = feet(bx, bz) - (i == 0 || i >= size - 2 || (i & 3) == 3 ? 1 : 0);
                if (y < feet(bx, bz) || get(bx, y, bz).canBeReplaced()) {
                    clear(bx, feet(bx, bz), bz, 1);
                    set(bx, y, bz, log(ModBlocks.LEPIDODENDRON_WOOD.get(), Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
            angle += (random.nextDouble() - 0.5) * 0.9;
            px += Math.cos(angle);
            pz += Math.sin(angle);
        }
    }

    /** Un árbol que el viento no dejó crecer: todos miran para el mismo lado. */
    private void bent(net.minecraft.util.RandomSource random, int x, int y, int z) {
        BlockState soil = get(x, y - 1, z);
        if (!soil.isSolid() || !get(x, y, z).canBeReplaced() || !get(x, y + 1, z).isAir() || !get(x, y + 3, z).isAir()) {
            return;
        }
        double wind = wind(relief);
        Block wood = (relief.isDry() ? ModBlocks.WALCHIA_LOG : ModBlocks.CORDAITES_LOG).get();
        BlockState wooden = (relief.isDry() ? ModBlocks.WALCHIA_WOOD : ModBlocks.CORDAITES_WOOD).get().defaultBlockState();
        BlockState leaves = (relief.isDry() ? ModBlocks.WALCHIA_LEAVES : ModBlocks.CORDAITES_LEAVES).get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int rise = 1 + random.nextInt(2);
        int long_ = 3 + random.nextInt(3);
        for (int i = 0; i < rise; i++) {
            loose(x, y + i, z, log(wood, Direction.Axis.Y), false);
        }
        double turn = wind + (random.nextDouble() - 0.5) * 0.3;
        for (int i = 0; i <= long_; i++) {
            int bx = x + (int) Math.round(Math.cos(turn) * i);
            int bz = z + (int) Math.round(Math.sin(turn) * i);
            // Sube un poco y se acuesta: el tronco queda a la vista del lado del viento.
            int by = y + rise + Math.min(i, 2) + (i > 3 ? 1 : 0) - (i > 0 ? 1 : 0);
            loose(bx, by, bz, wooden, false);
            if (i < 2) {
                continue;
            }
            // La copa, rala y tirada hacia donde va el viento.
            int wide = i >= long_ - 1 ? 1 : 0;
            for (int dx = -wide; dx <= wide; dx++) {
                for (int dz = -wide; dz <= wide; dz++) {
                    if (random.nextInt(5) > 0) {
                        loose(bx + dx, by + 1, bz + dz, leaves, true);
                    }
                    if (wide > 0 && dx * Math.cos(turn) + dz * Math.sin(turn) > -0.3 && random.nextInt(3) > 0) {
                        loose(bx + dx, by, bz + dz, leaves, true);
                    }
                }
            }
            if (i == long_) {
                int tx = x + (int) Math.round(Math.cos(turn) * (i + 2));
                int tz = z + (int) Math.round(Math.sin(turn) * (i + 2));
                loose(tx, by + 1, tz, leaves, true);
                loose(tx, by, tz, leaves, true);
            }
        }
    }

    /** Hacia dónde sopla, para todo el mundo igual. */
    static double wind(Relief relief) {
        return Math.floorMod(relief.seed() * 31L + 7L, 16L) * Math.PI / 8.0;
    }

    /** Puede salir del chunk: los de al lado ya tienen su suelo. */
    private void loose(int x, int y, int z, BlockState state, boolean leaf) {
        BlockState old = get(x, y, z);
        if (old.isAir() || !leaf && old.canBeReplaced() && old.getFluidState().isEmpty()) {
            level.setBlock(pos.set(x, y, z), state, 2);
        }
    }
}
