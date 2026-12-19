const float OXEVYBUNDLE_WAVE_WIDTH = 10.0;
const float OXEVYBUNDLE_WAVE_DEPTH = 4.0;
const float OXEVYBUNDLE_WAVE_CREST = 0.5;

float oxevybundle_front(vec3 oxevybundle_position) {
    if (oxevybundle_LobbyWave == vec4(0.0)) {
        return 1.0;
    }
    float fromAim = max(dot(oxevybundle_position.xz, oxevybundle_LobbyWave.xy) - oxevybundle_LobbyWave.z, 0.0);
    return oxevybundle_LobbyWave.w - fromAim;
}

float oxevybundle_lift(vec3 oxevybundle_position) {
    if (oxevybundle_LobbyWave == vec4(0.0)) {
        return 0.0;
    }
    float risen = clamp(oxevybundle_front(oxevybundle_position) / OXEVYBUNDLE_WAVE_WIDTH, 0.0, 1.0);
    float eased = risen * risen * (3.0 - 2.0 * risen);
    float crest = sin(risen * 3.14159) * OXEVYBUNDLE_WAVE_CREST;
    return (eased - 1.0) * OXEVYBUNDLE_WAVE_DEPTH + crest;
}
