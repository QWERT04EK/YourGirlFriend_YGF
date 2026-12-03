package com.qwert04ek.yourgirlfriend;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@Mod(YourGirlFriendMod.MOD_ID)
public class YourGirlFriendMod {
    public static final String MOD_ID = "yourgirlfriend";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<EntityType<GirlfriendEntity>> GIRLFRIEND = ENTITIES.register("girlfriend",
            () -> EntityType.Builder.of(GirlfriendEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .build("girlfriend"));

    public static final RegistryObject<Item> SUMMON_HEART = ITEMS.register("summon_heart",
            () -> new Item(new Item.Properties().stacksTo(1)) {
                @Override
                public InteractionResult useOn(UseOnContext ctx) {
                    if (!ctx.getLevel().isClientSide && ctx.getLevel() instanceof ServerLevel sl) {
                        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
                        GirlfriendEntity gf = GIRLFRIEND.get().create(sl);
                        if (gf != null) {
                            gf.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                            if (ctx.getPlayer() != null) gf.tame(ctx.getPlayer());
                            gf.updateNameTag();
                            sl.addFreshEntity(gf);
                            if (ctx.getPlayer() != null) {
                                ctx.getPlayer().sendSystemMessage(Component.literal("§d[YGF] §fПодруга появилась! Пиши ей в чат через §e!Привет §fили дари цветы/алмазы!"));
                            }
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            });

    public YourGirlFriendMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modBus);
        ITEMS.register(modBus);

        modBus.addListener(this::registerAttributes);
        modBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);

        GeminiBrain.loadConfig();
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GIRLFRIEND.get(), GirlfriendEntity.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(new ItemStack(SUMMON_HEART.get()));
        }
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        String msg = event.getRawText();
        if (msg.startsWith("!")) {
            ServerPlayer player = event.getPlayer();
            String question = msg.substring(1).trim();
            if (question.isEmpty()) return;

            List<GirlfriendEntity> list = player.serverLevel().getEntitiesOfClass(
                    GirlfriendEntity.class, player.getBoundingBox().inflate(32.0));
            if (!list.isEmpty()) {
               GeminiBrain.askGirlfriend(player, list.get(0), question, false);
            } else {
                player.sendSystemMessage(Component.literal("§c[YGF] §fРядом нет твоей подруги! Призови её с помощью §dСердца Призыва§f."));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(GIRLFRIEND.get(), GirlfriendRenderer::new);
        }
    }
}
