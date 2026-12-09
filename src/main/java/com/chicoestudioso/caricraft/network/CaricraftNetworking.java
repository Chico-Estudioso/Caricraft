package com.chicoestudioso.caricraft.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registro de los tipos de payload (común a cliente y servidor). */
public final class CaricraftNetworking {
    private CaricraftNetworking() {
    }

    public static void registerPayloadTypes() {
        PayloadTypeRegistry.playC2S().register(PhoneActionPayload.TYPE, PhoneActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PhoneSnapshotPayload.TYPE, PhoneSnapshotPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PhoneNotifyPayload.TYPE, PhoneNotifyPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PhotoUploadPayload.TYPE, PhotoUploadPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PhotoDataPayload.TYPE, PhotoDataPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(HudProbePayload.TYPE, HudProbePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HudInfoPayload.TYPE, HudInfoPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HudStatePayload.TYPE, HudStatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ToolBeltPayload.TYPE, ToolBeltPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ElevatorPayload.TYPE, ElevatorPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TownPlanPayload.TYPE, TownPlanPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RanchEggsPayload.TYPE, RanchEggsPayload.CODEC);
    }
}
