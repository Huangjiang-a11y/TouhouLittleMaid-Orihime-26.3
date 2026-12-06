package com.github.tartaricacid.touhoulittlemaid.client.resource.models;

import com.github.tartaricacid.touhoulittlemaid.api.animation.IAnimation;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.EntityMaidModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.state.EntityMaidRenderState;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.MaidModelInfo;
import com.google.common.collect.Maps;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

public final class MaidModels extends AbstractClientModels<EntityMaidModel, MaidModelInfo, EntityMaidRenderState> {
    private static @Nullable MaidModels INSTANCE;
    /**
     * 彩蛋模型，用彩蛋的 tag 命中某个已有模型
     */
    private final HashMap<String, String> easterEggNormalTagModelIdMap;
    private final HashMap<String, String> easterEggEncryptTagModelIdMap;
    /**
     * 模型/信息/动画三张表的合并缓存。
     * 渲染状态提取每帧都要查这三样，逐个 getModel/getInfo/getAnimation 会分配三个 Optional；
     * 合并成一次 key 查找，模型包重载时随 clearAll 一起清空。
     */
    private final HashMap<String, ModelBundle> bundleCache = Maps.newHashMap();

    private MaidModels() {
        super("maid_model.json", DefaultPackConstant.MAID_SORT);
        this.easterEggNormalTagModelIdMap = Maps.newHashMap();
        this.easterEggEncryptTagModelIdMap = Maps.newHashMap();
    }

    public static MaidModels getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new MaidModels();
        }
        return INSTANCE;
    }

    @Override
    public void clearAll() {
        super.clearAll();
        this.easterEggNormalTagModelIdMap.clear();
        this.easterEggEncryptTagModelIdMap.clear();
        this.bundleCache.clear();
    }

    /**
     * 合并后的模型信息，任何一项都可能为 null；整条都不存在时返回 null。
     */
    public record ModelBundle(EntityMaidModel model, MaidModelInfo info,
                              List<IAnimation<EntityMaidRenderState>> animations) {
    }

    public @Nullable ModelBundle getBundle(String modelId) {
        if (bundleCache.containsKey(modelId)) {
            return bundleCache.get(modelId);
        }
        EntityMaidModel model = idModelMap.get(modelId);
        MaidModelInfo info = idInfoMap.get(modelId);
        List<IAnimation<EntityMaidRenderState>> animations = idAnimationMap.get(modelId);
        if (model == null && info == null && animations == null) {
            bundleCache.put(modelId, null);
            return null;
        }
        ModelBundle bundle = new ModelBundle(model, info, animations == null ? List.of() : animations);
        bundleCache.put(modelId, bundle);
        return bundle;
    }

    public boolean containsInfo(String modelId) {
        return idInfoMap.containsKey(modelId);
    }

    public Optional<String> getEasterEggNormalTagModelId(String tag) {
        return Optional.ofNullable(this.easterEggNormalTagModelIdMap.get(tag));
    }

    public Optional<String> getEasterEggEncryptTagModelId(String tag) {
        return Optional.ofNullable(this.easterEggEncryptTagModelIdMap.get(tag));
    }

    public void putEasterEggNormalTagModelId(String tag, String modelId) {
        this.easterEggNormalTagModelIdMap.put(tag, modelId);
    }

    public void putEasterEggEncryptTagModelId(String tag, String modelId) {
        this.easterEggEncryptTagModelIdMap.put(tag, modelId);
    }
}
