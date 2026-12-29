package dev.emi.emi.mixin;

import java.lang.ref.WeakReference;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.emi.emi.EmiClient;
import dev.emi.emi.bom.BoM;
import dev.emi.emi.planner.ProductionPlanner;
import dev.emi.emi.runtime.EmiHistory;
import dev.emi.emi.runtime.EmiLog;
import dev.emi.emi.runtime.EmiReloadManager;
import dev.emi.emi.screen.FavoriteGroupSidebar;

@Mixin(Minecraft.class)
public class MinecraftClientMixin {
	@Shadow
	public ClientLevel level;

	@Inject(at = @At("RETURN"), method = "reloadResourcePacks(Z)Ljava/util/concurrent/CompletableFuture;")
	private void reloadResources(boolean force, CallbackInfoReturnable<CompletableFuture<Void>> info) {
		CompletableFuture<Void> future = info.getReturnValue();
		Minecraft client = Minecraft.getInstance();
		if (future != null && client.level != null) {
			WeakReference<ClientLevel> world = new WeakReference<>(client.level);
			future.thenRunAsync(() -> {
				if (client.level != null && client.level == world.get() && client.level.getRecipeManager() != null) {
					EmiReloadManager.reload();
				}
			}, client);
		}
	}

	@Inject(at = @At("RETURN"), method = "tick()V")
	private void emi$favoriteCraftTick(CallbackInfo info) {
		FavoriteGroupSidebar.tick();
	}

	@Inject(at = @At("HEAD"), method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V")
	private void disconnect(CallbackInfo info) {
		EmiLog.info("Disconnecting from server, EMI data cleared");
		EmiHistory.clear();
		BoM.tree = null;
		BoM.craftingMode = false;
		ProductionPlanner.cancelPendingRecipeReplacement();
		EmiReloadManager.clear();
		EmiClient.onServer = false;
	}
}
