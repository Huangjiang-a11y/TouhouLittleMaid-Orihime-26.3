package cn.sh1rocu.touhoulittlemaid.util.kilt;

import com.mojang.blaze3d.audio.Channel;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

// From Kilt
public class SoundConsumerStorage {
    // The sound engine is lambda hell, and so we have to use this storage to be able to ensure that the channel access execute inject in
    // ChannelAccessHandleMixin will actually be run in the correct places. We also can't wrap the consumer, because otherwise,
    // some other mod that tries to do the same thing will cause either us or them to fail.
    // 弱引用集，而不是 HashSet：移除方 ChannelAccessHandleMixin 的注入点在原版
    // `if (this.channel != null) consumer.accept(channel)` 内部，声道池占满、拿不到声道的音效
    // 根本不会触发注入，那个 consumer 就永远留在集合里。弱引用是安全的：排队期间声音执行器
    // 强引用着它，移除时又作为实参传进来，两个时刻都强可达；只有已经没人引用、按定义也不可能
    // 再被 remove 找到的漏网条目会被回收。
    public static final Set<Consumer<Channel>> soundConsumerChannels =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
}