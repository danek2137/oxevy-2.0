vec4 oxevybundle_vertex() {
    vec4 oxevybundle_position = gl_Vertex;
    oxevybundle_position.y += oxevybundle_lift(oxevybundle_position.xyz);
    return oxevybundle_position;
}
