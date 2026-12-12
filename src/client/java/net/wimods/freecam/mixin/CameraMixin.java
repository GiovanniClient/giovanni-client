/*
 * Copyright (c) 2026-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.freecam.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.wimods.freecam.WiFreecam;

@Mixin(Camera.class)
public abstract class CameraMixin implements TrackedWaypoint.Camera
{
	@Shadow
	private boolean detached;
	
	@Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
			shift = At.Shift.AFTER))
	private void onUpdate(DeltaTracker deltaTracker, CallbackInfo ci)
	{
		WiFreecam freecam = WiFreecam.INSTANCE;
		if(!freecam.isEnabled())
			return;
		
		float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(true);
		detached = true;
		setPosition(freecam.getCamPos(partialTicks));
		if(!isPanoramicMode())
			setRotation(freecam.getCamYaw(), freecam.getCamPitch());
	}

	/**
	 * Turns off smart culling when in Freecam, making things like caves
	 * become visible that would normally be hidden behind other blocks and
	 * thus skipped for better rendering performance.
	 */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void onExtractRenderState(CameraRenderState cameraState,
		DeltaTracker deltaTracker, CallbackInfo ci)
	{
		if(WiFreecam.INSTANCE.isEnabled())
			cameraState.smartCull = false;
	}
	
	@Shadow
	public abstract boolean isPanoramicMode();

	@Shadow
	protected abstract void setPosition(Vec3 pos);
	
	@Shadow
	protected abstract void setRotation(float yaw, float pitch);
}
