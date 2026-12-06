package com.github.tartaricacid.touhoulittlemaid.entity.task;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.common.GunCommonUtil;
import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TaskManager {
    private static final IMaidTask IDLE_TASK = new TaskIdle();

    private static Map<Identifier, IMaidTask> TASK_MAP = Maps.newHashMap();
    /**
     * 按注册时的字符串 id 直接索引。女仆的 TaskData 里存的就是字符串，
     * 以前每次 getTask() 都要 Identifier.parse(...) 再查表——这个调用在
     * 渲染状态提取、音效、粒子等路径里每帧/每 tick 都会走，属于白付的解析与分配。
     */
    private static Map<String, IMaidTask> TASK_ID_MAP = Maps.newHashMap();
    private static List<IMaidTask> TASK_INDEX = Lists.newArrayList();

    private TaskManager() {
    }

    public static void init() {
        TaskManager manager = new TaskManager();
        manager.add(IDLE_TASK);
        manager.add(new TaskAttack());
        manager.add(new TaskBowAttack());
        manager.add(new TaskCrossBowAttack());
        manager.add(new TaskDanmakuAttack());
        manager.add(new TaskTridentAttack());

        // 枪械类模组兼容，因为 task 注册比较早，需要在此处处理

        manager.add(new TaskNormalFarm());
        manager.add(new TaskSugarCane());
        manager.add(new TaskMelon());
        manager.add(new TaskCocoa());
        manager.add(new TaskHoney());
        manager.add(new TaskGrass());
        manager.add(new TaskSnow());
        manager.add(new TaskFeedOwner());
        manager.add(new TaskShears());
        manager.add(new TaskMilk());
        manager.add(new TaskTorch());
        manager.add(new TaskFeedAnimal());
        manager.add(new TaskFishing());
        manager.add(new TaskExtinguishing());
        manager.add(new TaskBoardGames());
        // 枪械任务：装了 TaCZ 才加（见 GunCommonUtil）
        GunCommonUtil.initAndAddTask(manager);

        for (ILittleMaid littleMaid : TouhouLittleMaid.EXTENSIONS) {
            littleMaid.addMaidTask(manager);
        }
        TASK_MAP = ImmutableMap.copyOf(TASK_MAP);
        TASK_ID_MAP = ImmutableMap.copyOf(TASK_ID_MAP);
        TASK_INDEX = ImmutableList.copyOf(TASK_INDEX);
    }

    /**
     * 获取 Task
     */
    public static Optional<IMaidTask> findTask(Identifier uid) {
        return Optional.ofNullable(TASK_MAP.get(uid));
    }

    /**
     * 字符串 id 版本，避免调用方为了查表先构造一个 Identifier。
     * 查不到时返回待命任务，与原来 {@code findTask(...).orElse(getIdleTask())} 的行为一致。
     */
    public static IMaidTask findTask(String taskId) {
        IMaidTask task = TASK_ID_MAP.get(taskId);
        return task == null ? IDLE_TASK : task;
    }

    /**
     * 默认 Task
     */
    public static IMaidTask getIdleTask() {
        return IDLE_TASK;
    }

    public static Map<Identifier, IMaidTask> getTaskMap() {
        return TASK_MAP;
    }

    public static List<IMaidTask> getTaskIndex() {
        return TASK_INDEX;
    }

    /**
     * 获取非隐藏 Task 列表
     */
    public static List<IMaidTask> getNotHiddenTaskList(EntityMaid maid) {
        List<IMaidTask> result = Lists.newArrayList();
        for (IMaidTask task : TASK_INDEX) {
            if (!task.isHidden(maid)) {
                result.add(task);
            }
        }
        return result;
    }

    /**
     * 注册 Task
     */
    public void add(IMaidTask task) {
        TASK_MAP.put(task.getUid(), task);
        TASK_ID_MAP.put(task.getUid().toString(), task);
        TASK_INDEX.add(task);
    }
}
