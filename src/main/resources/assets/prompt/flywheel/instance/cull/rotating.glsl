void flw_transformBoundingSphere(in FlwInstance i, inout vec3 center, inout float radius) {
    // Every turn about the block's middle stays inside this sphere.
    radius += length(center - 0.5);
    center = i.position + 0.5;
}
