package io.github.yol17.finalera.client.fall;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.FinalEra;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Las mallas y las fotos de la caída. Las fotos se leen aparte mientras el jugador se acerca a la ruina, y se sueltan al terminar. */
public final class FallArt {
    private static final String[] ERAS = {"presente", "cretacico", "jurasico", "triasico", "erupcion", "carbonifero"};
    private static final int PHOTOS = 3;
    private static final int TUBE_SIDES = 56;
    private static final int TUBE_RINGS = 90;
    private static final int SPECKS = 520;
    /** Cinco por siete, como la letra del juego. */
    private static final String[] DIGITS = {
            "01110 10001 10001 10001 10001 10001 01110", "00100 01100 00100 00100 00100 00100 01110", "01110 10001 00001 00110 01000 10000 11111", "01110 10001 00001 00110 00001 10001 01110",
            "00010 00110 01010 10010 11111 00010 00010", "11111 10000 11110 00001 00001 10001 01110", "00110 01000 10000 11110 10001 10001 01110", "11111 00001 00010 00100 01000 01000 01000",
            "01110 10001 10001 01110 10001 10001 01110", "01110 10001 10001 01111 00001 00010 01100"};

    private static FallArt current;
    private static int idle;

    private final List<CompletableFuture<NativeImage>> reading = new ArrayList<>();
    private final int[] textures = new int[ERAS.length * PHOTOS + 1];
    private int uploaded;
    final List<VertexBuffer> shapes = new ArrayList<>();
    final List<VertexBuffer> texts = new ArrayList<>();
    final VertexBuffer tube;
    final VertexBuffer specks;
    final VertexBuffer screen;
    final VertexBuffer bolts = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);

    /** Empieza a prepararla sin trabar el juego. Se puede llamar en cada tick. */
    public static void prepare() {
        idle = 0;
        if (current == null) {
            current = new FallArt();
        }
        current.upload(1);
    }

    /** Lista para dibujar; si falta algo, espera. */
    static FallArt get() {
        idle = 0;
        if (current == null) {
            current = new FallArt();
        }
        current.upload(current.textures.length);
        return current;
    }

    /** Una vez por tick: la suelta cuando hace rato que nadie la usa. */
    public static void rest() {
        if (current != null && ++idle > 200) {
            FallArt old = current;
            current = null;
            old.close();
        }
    }

    private FallArt() {
        for (int i = 0; i < textures.length; i++) {
            String name = i == ERAS.length * PHOTOS ? "noise" : ERAS[i / PHOTOS] + "_" + i % PHOTOS;
            ResourceLocation at = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/fall/" + name + ".png");
            reading.add(CompletableFuture.supplyAsync(() -> {
                try (InputStream file = Minecraft.getInstance().getResourceManager().open(at)) {
                    return NativeImage.read(NativeImage.Format.RGBA, file);
                } catch (Exception broken) {
                    FinalEra.LOGGER.error("No se pudo leer {}", at, broken);
                    return new NativeImage(16, 16, true);
                }
            }, Util.backgroundExecutor()));
        }
        for (Descent.Shape shape : Descent.SHAPES) {
            shapes.add(mesh(DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, buffer -> {
                float[] d = shape.data;
                for (int i = 0; i < d.length; i += Descent.Shape.STRIDE) {
                    buffer.addVertex(d[i], d[i + 1], d[i + 2]).setUv(d[i + 3], d[i + 4]).setColor(d[i + 5], d[i + 6], d[i + 7], d[i + 8]).setNormal(d[i + 9], d[i + 10], d[i + 11]);
                }
            }));
        }
        for (String text : Descent.TEXTS) {
            texts.add(mesh(DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, buffer -> write(buffer, text)));
        }
        int[][] corners = {{0, 0}, {1, 0}, {0, 1}, {0, 1}, {1, 0}, {1, 1}};
        tube = mesh(DefaultVertexFormat.POSITION, buffer -> {
            for (int ring = 0; ring < TUBE_RINGS; ring++) {
                for (int side = 0; side < TUBE_SIDES; side++) {
                    for (int[] corner : corners) {
                        buffer.addVertex((side + corner[0]) / (float) TUBE_SIDES, (ring + corner[1]) / (float) TUBE_RINGS, 0.0F);
                    }
                }
            }
        });
        Random random = new Random(5L);
        specks = mesh(DefaultVertexFormat.POSITION_TEX_COLOR, buffer -> {
            for (int i = 0; i < SPECKS; i++) {
                float[] dice = new float[7];
                for (int k = 0; k < 7; k++) {
                    dice[k] = random.nextFloat();
                }
                for (int[] corner : corners) {
                    buffer.addVertex(dice[0], dice[1], dice[2]).setUv(corner[0], corner[1]).setColor(dice[3], dice[4], dice[5], dice[6]);
                }
            }
        });
        screen = mesh(DefaultVertexFormat.POSITION, buffer -> {
            for (int[] corner : corners) {
                buffer.addVertex(corner[0] * 2.0F - 1.0F, corner[1] * 2.0F - 1.0F, 0.0F);
            }
        });
    }

    int photo(int era, int which) {
        return textures[era * PHOTOS + which];
    }

    int noise() {
        return textures[ERAS.length * PHOTOS];
    }

    private void upload(int most) {
        RenderSystem.assertOnRenderThread();
        for (; uploaded < textures.length && most > 0 && (most > 1 || reading.get(uploaded).isDone()); most--, uploaded++) {
            try (NativeImage image = reading.get(uploaded).join()) {
                boolean tile = uploaded == ERAS.length * PHOTOS;
                int levels = 31 - Integer.numberOfLeadingZeros(Math.min(image.getWidth(), image.getHeight())) - 2;
                int id = textures[uploaded] = TextureUtil.generateTextureId();
                TextureUtil.prepareImage(id, levels, image.getWidth(), image.getHeight());
                image.upload(0, 0, 0, false);
                GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                int wrap = tile ? GL11.GL_REPEAT : 0x812F;
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
            }
        }
    }

    private static VertexBuffer mesh(VertexFormat format, Consumer<BufferBuilder> fill) {
        VertexBuffer mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
        fill(mesh, format, fill);
        return mesh;
    }

    static void fill(VertexBuffer mesh, VertexFormat format, Consumer<BufferBuilder> fill) {
        try (ByteBufferBuilder memory = new ByteBufferBuilder(4096)) {
            BufferBuilder buffer = new BufferBuilder(memory, VertexFormat.Mode.TRIANGLES, format);
            fill.accept(buffer);
            mesh.bind();
            mesh.upload(buffer.buildOrThrow());
            VertexBuffer.unbind();
        }
    }

    /** Un número hecho de cubitos. */
    private static void write(BufferBuilder buffer, String text) {
        Random random = new Random(3L);
        float wide = text.length() * 6 - 1;
        for (int i = 0; i < text.length(); i++) {
            String[] rows = DIGITS[text.charAt(i) - '0'].split(" ");
            for (int y = 0; y < 7; y++) {
                for (int x = 0; x < 5; x++) {
                    if (rows[y].charAt(x) == '1') {
                        cube(buffer, random, i * 6 + x - wide / 2.0F + 0.5F, 3 - y);
                    }
                }
            }
        }
    }

    private static void cube(BufferBuilder buffer, Random random, float x, float y) {
        float[] dice = {random.nextFloat(), random.nextFloat(), random.nextFloat(), random.nextFloat()};
        int[][] corners = {{-1, -1}, {1, -1}, {-1, 1}, {-1, 1}, {1, -1}, {1, 1}};
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int[] corner : corners) {
                    float[] at = new float[3];
                    at[axis] = side;
                    at[(axis + 1) % 3] = corner[0];
                    at[(axis + 2) % 3] = corner[1];
                    buffer.addVertex(x + at[0] * 0.46F, y + at[1] * 0.46F, at[2] * 0.46F).setUv((corner[0] + 1) / 2.0F, (corner[1] + 1) / 2.0F)
                            .setColor(dice[0], dice[1], dice[2], dice[3]).setNormal(axis == 0 ? side : 0.0F, axis == 1 ? side : 0.0F, axis == 2 ? side : 0.0F);
                }
            }
        }
    }

    private void close() {
        for (; uploaded < textures.length; uploaded++) {
            reading.get(uploaded).thenAccept(NativeImage::close);
        }
        for (int id : textures) {
            if (id != 0) {
                TextureUtil.releaseTextureId(id);
            }
        }
        shapes.forEach(VertexBuffer::close);
        texts.forEach(VertexBuffer::close);
        tube.close();
        specks.close();
        screen.close();
        bolts.close();
    }
}
