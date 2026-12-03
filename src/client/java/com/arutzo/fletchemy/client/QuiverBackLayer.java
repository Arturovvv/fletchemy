package com.arutzo.fletchemy.client;

import com.arutzo.fletchemy.item.QuiverItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** 3D-модель колчана. Данные деталей и UV экспортированы из Blockbench. */
public class QuiverBackLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "fletchemy", "textures/entity/quiver_back_3d.png"
    );

    // Биты скрытых граней по порядку north, east, south, west, up, down.
    private static final int[] HIDDEN_FACES = {
            0, 2, 8, 16, 0, 0, 0, 0, 0, 5, 5, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10, 0,
            0, 0, 0, 0, 48, 48, 0, 32, 0, 2, 34, 34,
            8, 40, 40, 32, 0, 2, 34, 34, 8, 40, 40, 32,
            0, 2, 34, 34, 8, 40, 40, 32, 0, 2, 34, 34,
            8, 40, 40, 32, 0, 2, 34, 34, 8, 40, 40,
    };

    // Модели пяти стрел идут после основы: по 8 кубов на стрелу.
    private static final int FIRST_ARROW_CUBE = 31;
    private static final int CUBES_PER_ARROW = 8;

    // x1, y1, z1, x2, y2, z2 — в координатах исходной модели.
    private static final float[][] CUBES = {
            {-1.991616F, 4.25624F, -1.6192F, 1.991616F, 13.56664F, 1.6192F}, // Основа кожи
            {-2.323552F, 5.06584F, -1.37632F, -1.991616F, 13.16184F, 1.37632F}, // Левый кожаный край
            {1.991616F, 5.06584F, -1.37632F, 2.323552F, 13.16184F, 1.37632F}, // Правый кожаный край
            {-1.726067F, 3.77048F, -1.29536F, 1.726067F, 4.41816F, 1.29536F}, // Дно
            {-1.858842F, 4.17528F, 1.57872F, 1.858842F, 4.82296F, 1.716352F}, // Нижняя кайма
            {-1.626486F, 5.06584F, 1.627296F, -1.228163F, 11.78552F, 1.683968F}, // Светлая вставка слева
            {1.493712F, 5.1468F, 1.627296F, 1.925229F, 12.51416F, 1.683968F}, // Тень кожи справа
            {-2.223971F, 13.16184F, 1.09296F, 2.223971F, 13.85F, 1.8216F}, // Обод передний
            {-2.223971F, 13.16184F, -1.8216F, 2.223971F, 13.85F, -1.09296F}, // Обод задний
            {-2.223971F, 13.16184F, -1.09296F, -1.792454F, 13.85F, 1.09296F}, // Обод левый
            {1.792454F, 13.16184F, -1.09296F, 2.223971F, 13.85F, 1.09296F}, // Обод правый
            {-2.02481F, 13.590928F, 1.829696F, 2.02481F, 13.712368F, 1.853984F}, // Верхний шов
            {-1.759261F, 5.63256F, 1.692064F, -1.60657F, 5.924016F, 1.716352F}, // Стежок 0
            {-1.759261F, 6.60408F, 1.692064F, -1.60657F, 6.895536F, 1.716352F}, // Стежок 1
            {-1.759261F, 7.5756F, 1.692064F, -1.60657F, 7.867056F, 1.716352F}, // Стежок 2
            {-1.759261F, 8.54712F, 1.692064F, -1.60657F, 8.838576F, 1.716352F}, // Стежок 3
            {-1.759261F, 9.51864F, 1.692064F, -1.60657F, 9.810096F, 1.716352F}, // Стежок 4
            {-1.759261F, 10.49016F, 1.692064F, -1.60657F, 10.781616F, 1.716352F}, // Стежок 5
            {-1.759261F, 11.46168F, 1.692064F, -1.60657F, 11.753136F, 1.716352F}, // Стежок 6
            {-1.360938F, 9.23528F, 1.692064F, -0.796646F, 9.96392F, 1.724448F}, // Кожаный блик 1
            {-1.095389F, 9.96392F, 1.692064F, -0.597485F, 10.57112F, 1.724448F}, // Кожаный блик 2
            {-1.095389F, 5.71352F, 1.692064F, -0.531098F, 6.32072F, 1.724448F}, // Кожаный блик 3
            {-2.223971F, 7.5756F, 1.724448F, 2.223971F, 8.50664F, 1.926848F}, // Пояс спереди
            {-2.389939F, 7.5756F, -1.53824F, -2.223971F, 8.50664F, 1.926848F}, // Пояс слева
            {2.223971F, 7.5756F, -1.53824F, 2.389939F, 8.50664F, 1.926848F}, // Пояс справа
            {-2.223971F, 7.5756F, -1.74064F, 2.223971F, 8.50664F, -1.53824F}, // Пояс сзади
            {-0.497904F, 8.369008F, 1.934944F, 0.497904F, 8.595696F, 2.080672F}, // Пряжка верх
            {-0.497904F, 7.49464F, 1.934944F, 0.497904F, 7.721328F, 2.080672F}, // Пряжка низ
            {-0.497904F, 7.721328F, 1.934944F, -0.318659F, 8.369008F, 2.080672F}, // Пряжка слева
            {0.318659F, 7.721328F, 1.934944F, 0.497904F, 8.369008F, 2.080672F}, // Пряжка справа
            {-0.066387F, 7.964208F, 2.088768F, 0.265549F, 8.126128F, 2.137344F}, // Язычок
            {-0.7216F, 13.4F, -0.83F, -0.4264F, 17.85F, -0.47F}, // Древко 1
            {-0.6724F, 13.9F, -0.46F, -0.5412F, 17.63F, -0.43F}, // Блик древка 1
            {-1.1316F, 15.5F, -0.81F, -0.7216F, 16.2F, -0.49F}, // Перо 1 -1 низ
            {-1.0414F, 16.2F, -0.81F, -0.7216F, 17.1F, -0.49F}, // Перо 1 -1 середина
            {-0.9184F, 17.1F, -0.81F, -0.7216F, 17.65F, -0.49F}, // Перо 1 -1 верх
            {-0.4264F, 15.5F, -0.81F, -0.0164F, 16.2F, -0.49F}, // Перо 1 1 низ
            {-0.4264F, 16.2F, -0.81F, -0.1066F, 17.1F, -0.49F}, // Перо 1 1 середина
            {-0.4264F, 17.1F, -0.81F, -0.2296F, 17.65F, -0.49F}, // Перо 1 1 верх
            {0.4264F, 13.4F, -0.83F, 0.7216F, 18F, -0.47F}, // Древко 2
            {0.4756F, 13.9F, -0.46F, 0.6068F, 17.78F, -0.43F}, // Блик древка 2
            {0.0164F, 15.65F, -0.81F, 0.4264F, 16.35F, -0.49F}, // Перо 2 -1 низ
            {0.1066F, 16.35F, -0.81F, 0.4264F, 17.25F, -0.49F}, // Перо 2 -1 середина
            {0.2296F, 17.25F, -0.81F, 0.4264F, 17.8F, -0.49F}, // Перо 2 -1 верх
            {0.7216F, 15.65F, -0.81F, 1.1316F, 16.35F, -0.49F}, // Перо 2 1 низ
            {0.7216F, 16.35F, -0.81F, 1.0414F, 17.25F, -0.49F}, // Перо 2 1 середина
            {0.7216F, 17.25F, -0.81F, 0.9184F, 17.8F, -0.49F}, // Перо 2 1 верх
            {-1.2546F, 13.4F, 0.37F, -0.9594F, 17.7F, 0.73F}, // Древко 3
            {-1.2054F, 13.9F, 0.74F, -1.0742F, 17.48F, 0.77F}, // Блик древка 3
            {-1.6646F, 15.35F, 0.39F, -1.2546F, 16.05F, 0.71F}, // Перо 3 -1 низ
            {-1.5744F, 16.05F, 0.39F, -1.2546F, 16.95F, 0.71F}, // Перо 3 -1 середина
            {-1.4514F, 16.95F, 0.39F, -1.2546F, 17.5F, 0.71F}, // Перо 3 -1 верх
            {-0.9594F, 15.35F, 0.39F, -0.5494F, 16.05F, 0.71F}, // Перо 3 1 низ
            {-0.9594F, 16.05F, 0.39F, -0.6396F, 16.95F, 0.71F}, // Перо 3 1 середина
            {-0.9594F, 16.95F, 0.39F, -0.7626F, 17.5F, 0.71F}, // Перо 3 1 верх
            {-0.1476F, 13.4F, 0.37F, 0.1476F, 18.2F, 0.73F}, // Древко 4
            {-0.0984F, 13.9F, 0.74F, 0.0328F, 17.98F, 0.77F}, // Блик древка 4
            {-0.5576F, 15.85F, 0.39F, -0.1476F, 16.55F, 0.71F}, // Перо 4 -1 низ
            {-0.4674F, 16.55F, 0.39F, -0.1476F, 17.45F, 0.71F}, // Перо 4 -1 середина
            {-0.3444F, 17.45F, 0.39F, -0.1476F, 18F, 0.71F}, // Перо 4 -1 верх
            {0.1476F, 15.85F, 0.39F, 0.5576F, 16.55F, 0.71F}, // Перо 4 1 низ
            {0.1476F, 16.55F, 0.39F, 0.4674F, 17.45F, 0.71F}, // Перо 4 1 середина
            {0.1476F, 17.45F, 0.39F, 0.3444F, 18F, 0.71F}, // Перо 4 1 верх
            {0.9594F, 13.4F, 0.37F, 1.2546F, 17.75F, 0.73F}, // Древко 5
            {1.0086F, 13.9F, 0.74F, 1.1398F, 17.53F, 0.77F}, // Блик древка 5
            {0.5494F, 15.4F, 0.39F, 0.9594F, 16.1F, 0.71F}, // Перо 5 -1 низ
            {0.6396F, 16.1F, 0.39F, 0.9594F, 17F, 0.71F}, // Перо 5 -1 середина
            {0.7626F, 17F, 0.39F, 0.9594F, 17.55F, 0.71F}, // Перо 5 -1 верх
            {1.2546F, 15.4F, 0.39F, 1.6646F, 16.1F, 0.71F}, // Перо 5 1 низ
            {1.2546F, 16.1F, 0.39F, 1.5744F, 17F, 0.71F}, // Перо 5 1 середина
            {1.2546F, 17F, 0.39F, 1.4514F, 17.55F, 0.71F}, // Перо 5 1 верх
    };

    public QuiverBackLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof QuiverItem) || player.isInvisible()) {
            return;
        }

        int visibleArrows = countFilledSlots(stack);

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        // Положение, утверждённое в игре.
        poseStack.translate(0.0D, 0.90D, 0.255D);
        // Blockbench: Y направлена вверх; в модели игрока Y направлена вниз.
        poseStack.scale(1.0F / 16.0F, -1.0F / 16.0F, 1.0F / 16.0F);
        // Наклон к правому плечу вокруг точки (0, 9, 0).
        poseStack.translate(0.0D, 9.0D, 0.0D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(35.0F));
        poseStack.translate(0.0D, -9.0D, 0.0D);

        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        for (int i = 0; i < CUBES.length; i++) {
            if (i >= FIRST_ARROW_CUBE
                    && (i - FIRST_ARROW_CUBE) / CUBES_PER_ARROW >= visibleArrows) {
                continue;
            }

            drawCube(vertices, pose, CUBES[i], i, light);
        }

        poseStack.popPose();
    }

    private static int countFilledSlots(ItemStack quiver) {
        NonNullList<ItemStack> contents =
                NonNullList.withSize(QuiverItem.SIZE, ItemStack.EMPTY);

        quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .copyInto(contents);

        int filledSlots = 0;
        for (ItemStack arrow : contents) {
            if (!arrow.isEmpty()) {
                filledSlots++;
            }
        }

        return filledSlots;
    }

    private static void drawCube(VertexConsumer out, PoseStack.Pose pose,
                                 float[] c, int cube, int light) {
        float x0=c[0], y0=c[1], z0=c[2], x1=c[3], y1=c[4], z1=c[5];
        // Порядок граней соответствует атласу. Грани полностью внутри непрозрачного корпуса пропущены.
        if ((HIDDEN_FACES[cube] & (1 << 0)) == 0) quad(out,pose,cube*6,light, 0,0,-1, x1,y1,z0, x0,y1,z0, x0,y0,z0, x1,y0,z0); // north
        if ((HIDDEN_FACES[cube] & (1 << 1)) == 0) quad(out,pose,cube*6+1,light, 1,0,0, x1,y1,z1, x1,y1,z0, x1,y0,z0, x1,y0,z1); // east
        if ((HIDDEN_FACES[cube] & (1 << 2)) == 0) quad(out,pose,cube*6+2,light, 0,0,1, x0,y1,z1, x1,y1,z1, x1,y0,z1, x0,y0,z1); // south
        if ((HIDDEN_FACES[cube] & (1 << 3)) == 0) quad(out,pose,cube*6+3,light, -1,0,0, x0,y1,z0, x0,y1,z1, x0,y0,z1, x0,y0,z0); // west
        if ((HIDDEN_FACES[cube] & (1 << 4)) == 0) quad(out,pose,cube*6+4,light, 0,1,0, x0,y1,z0, x1,y1,z0, x1,y1,z1, x0,y1,z1); // up
        if ((HIDDEN_FACES[cube] & (1 << 5)) == 0) quad(out,pose,cube*6+5,light, 0,-1,0, x0,y0,z1, x1,y0,z1, x1,y0,z0, x0,y0,z0); // down
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, int tile, int light,
                             float nx,float ny,float nz,
                             float ax,float ay,float az,float bx,float by,float bz,
                             float cx,float cy,float cz,float dx,float dy,float dz) {
        float u0=(tile % 32) / 32.0F, v0=(tile / 32) / 32.0F;
        float u1=u0+1.0F/32.0F, v1=v0+1.0F/32.0F;
        vertex(out,pose,light,ax,ay,az,u0,v0,nx,ny,nz);
        vertex(out,pose,light,bx,by,bz,u1,v0,nx,ny,nz);
        vertex(out,pose,light,cx,cy,cz,u1,v1,nx,ny,nz);
        vertex(out,pose,light,dx,dy,dz,u0,v1,nx,ny,nz);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, int light,
                               float x,float y,float z,float u,float v,float nx,float ny,float nz) {
        out.addVertex(pose,x,y,z).setColor(255,255,255,255).setUv(u,v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose,nx,ny,nz);
    }
}