vec3 oxevybundle_vaPosition() {
    vec3 oxevybundle_position = vaPosition + chunkOffset;
    oxevybundle_position.y += oxevybundle_lift(oxevybundle_position);
    return oxevybundle_position - chunkOffset;
}
