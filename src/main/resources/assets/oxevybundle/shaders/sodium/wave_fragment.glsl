const float OXEVYBUNDLE_RING_GAIN = 0.6;
const float OXEVYBUNDLE_RING_WIDTH = 7.0;
const float OXEVYBUNDLE_RING_RAMP = 28.0;
const float OXEVYBUNDLE_WAVE_SPEED = 28.0;

vec4 oxevybundle_lobbyReveal(vec4 color) {
    if (oxevybundle_waveFront <= 0.0) {
        discard;
    }
    if (oxevybundle_waveFront < OXEVYBUNDLE_RING_WIDTH) {
        float ring = 1.0 - clamp(oxevybundle_waveFront / OXEVYBUNDLE_RING_WIDTH, 0.0, 1.0);
        ring *= smoothstep(OXEVYBUNDLE_RING_WIDTH, OXEVYBUNDLE_RING_WIDTH + OXEVYBUNDLE_RING_RAMP, u_PolyLobbyWave.x * OXEVYBUNDLE_WAVE_SPEED);
        vec3 tint = u_FogColor.rgb / max(max(u_FogColor.r, max(u_FogColor.g, u_FogColor.b)), 0.05);
        color.rgb += mix(tint, vec3(1.0), ring) * OXEVYBUNDLE_RING_GAIN * ring * ring;
    }
    return color;
}
