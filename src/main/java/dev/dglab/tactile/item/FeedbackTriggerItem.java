package dev.dglab.tactile.item;

import dev.dglab.tactile.feedback.FeedbackCoordinator;
import dev.dglab.tactile.feedback.TriggerDef;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** 手持右键（use）即触发一条预配置的反馈指令的测试物品 */
public class FeedbackTriggerItem extends Item {

    private final TriggerDef def;

    public FeedbackTriggerItem(Settings settings, TriggerDef def) {
        super(settings);
        this.def = def;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient) {
            FeedbackCoordinator.getInstance().trigger(def);
        }
        return ActionResult.CONSUME;
    }

    @Override
    public ItemStack getDefaultStack() {
        return new ItemStack(this);
    }

    /** 强制显示配置的中文名称，不依赖语言文件/游戏语言设置 */
    @Override
    public Text getName() {
        return Text.literal(def.label());
    }

    @Override
    public Text getName(ItemStack stack) {
        return Text.literal(def.label());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return def.kind() == dev.dglab.tactile.feedback.FeedbackKind.PULSE;
    }
}