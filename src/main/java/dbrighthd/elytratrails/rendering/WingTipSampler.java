package dbrighthd.elytratrails.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import dbrighthd.elytratrails.ElytraTrails;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.config.pack.ResolvedSampleSettings;
import dbrighthd.elytratrails.config.pack.TrailPackConfigManager;
import dbrighthd.elytratrails.network.ClientPlayerConfigStore;
import dbrighthd.elytratrails.network.PlayerConfig;
import dbrighthd.elytratrails.util.ModelTransformationUtil;
import dbrighthd.elytratrails.util.ShaderChecksUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.feature.phase.TranslucentFeatureRenderPhase;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.*;

import static dbrighthd.elytratrails.ElytraTrailsClient.getConfig;
import static dbrighthd.elytratrails.util.ModelTransformationUtil.*;

public class WingTipSampler {
    private final SubmitNodeStorage submitStorage = new SubmitNodeStorage();
    public record EntityEmitters(List<Emitter> emitters, boolean changedModelVariant){}
    public record PlayerEmitters(boolean valid, List<Emitter> emitters){}
    public Map<Integer, List<Emitter>> gatheredTrailsThisFrame = new HashMap<>();
    public CameraRenderState cameraState;
    private Minecraft mc;
    private ModConfig config;

    public void frameSetup(Minecraft minecraft, ModConfig modConfig)
    {
        clearFrameCache();
        mc = minecraft;
        config = modConfig;
        Camera camera = minecraft.gameRenderer.mainCamera();
        cameraState = buildCameraState(camera);
    }

    public void clearFrameCache() {
        gatheredTrailsThisFrame.clear();
    }

    public @NotNull PlayerEmitters getPlayerTrailEmitterPositions(Avatar player, float partialTick) {
        if (mc.level == null || ShaderChecksUtil.isShadowPass()) return new PlayerEmitters(true, List.of());
        ModelFeatureRenderer.Submit<?> submit = extractElytraRenderState(player, partialTick);
        if (submit == null || !(submit.model() instanceof ElytraModel elytraModel) || !(submit.state() instanceof HumanoidRenderState humanoidState)) {
            return new PlayerEmitters(true, List.of());
        }
        if (submit.state() instanceof AvatarRenderState avatarState && avatarState.fallFlyingScale() < 1.0F) {
            return new PlayerEmitters(false, List.of());
        }
        elytraModel.setupAnim(humanoidState);
        PoseStack pose = new PoseStack();
        pose.last().set(submit.pose());
        Vec3 offset = new Vec3(humanoidState.x, humanoidState.y, humanoidState.z);
        List<Emitter> emitters = getVanillaTrailEmitters(pose, null, elytraModel, offset, player);
        if (config.alwaysSnapTrail) gatheredTrailsThisFrame.put(player.getId(), emitters);
        return new PlayerEmitters(true, emitters);
    }

    public void putOrAppendGatheredThisFrame(int eid, List<Emitter> emitters) {
        if (gatheredTrailsThisFrame.containsKey(eid)) {
            List<Emitter> newEmitters = new ArrayList<>(gatheredTrailsThisFrame.get(eid));
            newEmitters.addAll(emitters);
            gatheredTrailsThisFrame.put(eid, newEmitters);
            return;
        }
        gatheredTrailsThisFrame.put(eid, emitters);
    }

    public @NotNull EntityEmitters getEntityTrailEmitterPositions(Entity entity, float partialTick, ResolvedSampleSettings sampleSettings) {
        return new EntityEmitters(List.of(), false);
    }




    private @NotNull List<Emitter> getVanillaTrailEmitters(@NotNull PoseStack stack, @Nullable ModelPart elytraRoot, @NotNull ElytraModel model, @NotNull Vec3 entityWorldOffset, Avatar player) {
        ModelPart leftWing = model.leftWing;
        ModelPart rightWing = model.rightWing;
        Vec3 leftTip = computeTransformedWingTip(stack, elytraRoot, leftWing, ModelTransformationUtil.VANILLA_LEFT_WING_TIP, player);
        Vec3 rightTip = computeTransformedWingTip(stack, elytraRoot, rightWing, ModelTransformationUtil.VANILLA_RIGHT_WING_TIP, player);
        return List.of(
                new Emitter(leftTip.add(entityWorldOffset), true, "elytra", "/leftWingTip", true),
                new Emitter(rightTip.add(entityWorldOffset), false, "elytra", "/rightWingTip", true)
        );
    }

    private @NotNull Vec3 computeTransformedWingTip(@NotNull PoseStack stack, @Nullable ModelPart elytraRoot, @NotNull ModelPart wingRoot, @NotNull Vec3 localPos, Avatar player) {
        float wingspread = ModelTransformationUtil.computeWingOpenness(wingRoot);
        PlayerConfig playerConfig = ClientPlayerConfigStore.getOrDefault(player.getId());
        float xScale = (float) playerConfig.wingtipDepthPosition();
        float zScale = (float) ((1.0 + (playerConfig.wingtipVerticalPosition() * 2.0)) / 3.0);
        float yScale = (float) playerConfig.wingtipHorizontalPosition();
        if (playerConfig.trailMovesWithElytraAngle()) {
            xScale = Mth.lerp(wingspread, 0.33333f, 1.0f);
        }
        if (playerConfig.trailMovesWithAngleOfAttack()) {
            zScale = Mth.lerp(getSignedElytraAoACalculation(player), 0.33333f, 1.0f);
        }
        Vec3 scaledLocalTip = new Vec3(localPos.x * xScale, localPos.y * yScale, localPos.z * zScale);
        return transformLocalPoint(stack, elytraRoot, wingRoot, scaledLocalTip);
    }

    private @NotNull Vec3 transformLocalPoint(@NotNull PoseStack stack, @Nullable ModelPart elytraRoot, @NotNull ModelPart wingRoot, @NotNull Vec3 localPos) {
        stack.pushPose();
        if (elytraRoot != null && elytraRoot != wingRoot) {
            elytraRoot.translateAndRotate(stack);
        }
        wingRoot.translateAndRotate(stack);
        Vec3 point = ModelTransformationUtil.transformPoint(stack.last().pose(), localPos);
        stack.popPose();
        return point;
    }

    public void removeFromEmfCache(int entityId) {
    }

    public void removeAllEmfCache() {
    }
    private @NotNull CameraRenderState buildCameraState(@NotNull Camera camera) {
        CameraRenderState state = new CameraRenderState();
        state.pos = camera.position();
        state.blockPos = BlockPos.containing(camera.position());
        state.initialized = true;
        state.orientation = new Quaternionf(camera.rotation());
        return state;
    }

    @SuppressWarnings("unchecked")
    private ModelFeatureRenderer.Submit<?> extractElytraRenderState(Avatar player, float partialTick) {
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        AvatarRenderState state = new AvatarRenderState();

        EntityRenderer<@NotNull Avatar, @NotNull AvatarRenderState> renderer = (EntityRenderer<@NotNull Avatar, @NotNull AvatarRenderState>) dispatcher.getRenderer(state);
        renderer.extractRenderState(player, state, partialTick);

        submitStorage.getSubmitsPerOrder().clear();
        dispatcher.submit(state, cameraState, 0, 0, 0, new PoseStack(), submitStorage);
        return findElytraModelSubmit();
    }



    /**
     * I know this is super cursed but im not sure how else to get the accurate positions without requiring an entity to be rendered (so that I can get the wingtips in first person)n
     */
    private ModelFeatureRenderer.Submit<?> findElytraModelSubmit() {

        List<SubmitNode> submits = getAllModelSubmits();
        for (SubmitNode submit : submits) {
            if(submit instanceof ModelFeatureRenderer.Submit<?> modelSubmit && modelSubmit.model() instanceof ElytraModel)
            {
                return modelSubmit;
            }
        }

        return null;
    }

    private List<SubmitNode> getAllModelSubmits() {
        List<SubmitNode> out = new ArrayList<>();

        for (SubmitNodeCollection collection : submitStorage.getSubmitsPerOrder().values())
        {
            collectPhase(collection.solid, out);
            collectPhase(collection.oitTranslucent, out);
            collectPhase(collection.seeThrough, out);
            collectPhase(collection.translucentModels, out);
            collectPhase(collection.translucentBlocksAndItems, out);
        }
        return out;
    }

    private static void collectPhase(FeatureRenderPhase<? extends SubmitNode> phase, List<SubmitNode> out)
    {
        phase.sortInto((submit, _) -> out.add(submit));
    }
}