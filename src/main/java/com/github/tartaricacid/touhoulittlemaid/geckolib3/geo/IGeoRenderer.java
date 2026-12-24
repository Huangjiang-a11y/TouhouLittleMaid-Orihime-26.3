package com.github.tartaricacid.touhoulittlemaid.geckolib3.geo;

import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.render.built.GeoBone;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.render.built.GeoMesh;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.util.EModelRenderCycle;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.util.IRenderCycle;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

public interface IGeoRenderer<TState extends EntityRenderState, TData extends GeckoRenderData> {
    Vector3f C000 = new Vector3f();
    Vector3f C100 = new Vector3f();
    Vector3f C110 = new Vector3f();
    Vector3f C010 = new Vector3f();
    Vector3f C001 = new Vector3f();
    Vector3f C101 = new Vector3f();
    Vector3f C111 = new Vector3f();
    Vector3f C011 = new Vector3f();
    Vector3f dx = new Vector3f();
    Vector3f dy = new Vector3f();
    Vector3f dz = new Vector3f();
    Vector3f nx = new Vector3f();
    Vector3f ny = new Vector3f();
    Vector3f nz = new Vector3f();

    default void preSubmit(TState state, TData data, RenderContext ctx, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        if (getCurrentModelRenderCycle() == EModelRenderCycle.INITIAL) {
            if (data.transform != null) {
                poseStack.last().pose().mul(data.transform);
            }
        }
    }

    default void submit(TState state, TData data, RenderContext ctx, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType type) {
        submitNodeCollector.submitCustomGeometry(poseStack, type, (pose, vertexConsumer) -> {
            if (data.isClosed()) {
                return;
            }
            VertexConsumer finalVertexConsumer = vertexConsumer;
            data.modelState.visitRenderBones(pose, (bone, poseState) -> {
                renderCubesOfBone(bone, poseState, finalVertexConsumer, state, data);
            });
            data.close();
        });
        // 由于此时我们至少渲染了一次，因此让我们将循环设置为重复
        setCurrentModelRenderCycle(EModelRenderCycle.REPEATED);
    }

    default void renderCubesOfBone(GeoBone bone, PoseStack.Pose poseState, VertexConsumer buffer, TState state, GeckoRenderData data) {
        GeoMesh mesh = bone.cubes();
        
        var packedLight = bone.glow() ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
        var packedOverlay = data.overlayUV;
        var color = data.color;

        for (int i = 0; i < mesh.getCubeCount(); i++) {
            Matrix4f pose = poseState.pose();
            mesh.position(i).mulPosition(pose, C000);
            mesh.dx(i).mulDirection(pose, dx);
            mesh.dy(i).mulDirection(pose, dy);
            mesh.dz(i).mulDirection(pose, dz);

            C000.add(dx, C100);
            C100.add(dy, C110);
            C000.add(dy, C010);
            C000.add(dz, C001);
            C100.add(dz, C101);
            C110.add(dz, C111);
            C010.add(dz, C011);

            dx.cross(dy, nz).normalize();
            dy.cross(dz, nx).normalize();
            dz.cross(dx, ny).normalize();

            int faces = mesh.faces(i);
            boolean mirrored = (faces & 0b1000000) != 0;
            if (RenderSystem.getModelViewMatrixCopy().m32() != 0) {
                Matrix3f normal = poseState.normal();
                mesh.dx(i).cross(mesh.dy(i), nz);
                mesh.dy(i).cross(mesh.dz(i), nx);
                mesh.dz(i).cross(mesh.dx(i), ny);
                nx.mul(normal).normalize();
                ny.mul(normal).normalize();
                nz.mul(normal).normalize();
            }

            // 26.4 的实体管线使用 PER_FACE_LIGHTING，shader 会按 gl_FrontFacing 决定受光正负。
            // 镜像 cube 的 dx 为负，几何顶点缠绕方向与法线方向相反；这里翻转法线的同时必须
            // 一起反转每个面的顶点提交顺序，否则可见面变背面、取到 -light 而发黑。
            boolean flipWinding = mirrored != data.ctx.inventory();
            if (flipWinding) {
                nx.mul(-1);
                ny.mul(-1);
                nz.mul(-1);
            }

            if ((faces & 0b000001) != 0) // DOWN
            {
                emitQuad(buffer, flipWinding,
                        C101, mesh.downU0(i), mesh.downV1(i),
                        C001, mesh.downU1(i), mesh.downV1(i),
                        C000, mesh.downU1(i), mesh.downV0(i),
                        C100, mesh.downU0(i), mesh.downV0(i),
                        color, packedOverlay, packedLight, -ny.x, -ny.y, -ny.z);
            }
            if ((faces & 0b000010) != 0) // UP
            {
                emitQuad(buffer, flipWinding,
                        C110, mesh.upU0(i), mesh.upV1(i),
                        C010, mesh.upU1(i), mesh.upV1(i),
                        C011, mesh.upU1(i), mesh.upV0(i),
                        C111, mesh.upU0(i), mesh.upV0(i),
                        color, packedOverlay, packedLight, ny.x, ny.y, ny.z);
            }
            if ((faces & 0b000100) != 0) // NORTH
            {
                emitQuad(buffer, flipWinding,
                        C100, mesh.northU0(i), mesh.northV1(i),
                        C000, mesh.northU1(i), mesh.northV1(i),
                        C010, mesh.northU1(i), mesh.northV0(i),
                        C110, mesh.northU0(i), mesh.northV0(i),
                        color, packedOverlay, packedLight, -nz.x, -nz.y, -nz.z);
            }
            if ((faces & 0b001000) != 0) // SOUTH
            {
                emitQuad(buffer, flipWinding,
                        C001, mesh.southU0(i), mesh.southV1(i),
                        C101, mesh.southU1(i), mesh.southV1(i),
                        C111, mesh.southU1(i), mesh.southV0(i),
                        C011, mesh.southU0(i), mesh.southV0(i),
                        color, packedOverlay, packedLight, nz.x, nz.y, nz.z);
            }
            if ((faces & 0b010000) != 0) { // WEST
                emitQuad(buffer, flipWinding,
                        C000, mesh.westU0(i), mesh.westV1(i),
                        C001, mesh.westU1(i), mesh.westV1(i),
                        C011, mesh.westU1(i), mesh.westV0(i),
                        C010, mesh.westU0(i), mesh.westV0(i),
                        color, packedOverlay, packedLight, -nx.x, -nx.y, -nx.z);
            }
            if ((faces & 0b100000) != 0) { // EAST
                emitQuad(buffer, flipWinding,
                        C101, mesh.eastU0(i), mesh.eastV1(i),
                        C100, mesh.eastU1(i), mesh.eastV1(i),
                        C110, mesh.eastU1(i), mesh.eastV0(i),
                        C111, mesh.eastU0(i), mesh.eastV0(i),
                        color, packedOverlay, packedLight, nx.x, nx.y, nx.z);
            }
        }
    }

    static void emitVertex(VertexConsumer buffer, Vector3f corner, float u, float v,
                           int color, int packedOverlay, int packedLight,
                           float nx, float ny, float nz) {
        buffer.addVertex(corner.x, corner.y, corner.z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(nx, ny, nz);
    }

    static void emitQuad(VertexConsumer buffer, boolean flipWinding,
                         Vector3f c0, float u0, float v0,
                         Vector3f c1, float u1, float v1,
                         Vector3f c2, float u2, float v2,
                         Vector3f c3, float u3, float v3,
                         int color, int packedOverlay, int packedLight,
                         float nx, float ny, float nz) {
        if (flipWinding) {
            emitVertex(buffer, c3, u3, v3, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c2, u2, v2, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c1, u1, v1, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c0, u0, v0, color, packedOverlay, packedLight, nx, ny, nz);
        } else {
            emitVertex(buffer, c0, u0, v0, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c1, u1, v1, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c2, u2, v2, color, packedOverlay, packedLight, nx, ny, nz);
            emitVertex(buffer, c3, u3, v3, color, packedOverlay, packedLight, nx, ny, nz);
        }
    }

    @Nullable
    default RenderType getRenderType(GeckoRenderData data, boolean visible, boolean glowing) {
        var ctx = data.ctx;
        if (visible || (!ctx.level()) || ctx.irisShadow()) {
            return RenderTypes.entityCutout(data.texture);
        }
        if (glowing) {
            return RenderTypes.outline(data.texture);
        }
        return null;
    }

    @NotNull
    default IRenderCycle getCurrentModelRenderCycle() {
        return EModelRenderCycle.INITIAL;
    }

    default void setCurrentModelRenderCycle(IRenderCycle cycle) {
    }
}
