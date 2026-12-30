#include "flywheel:util/quaternion.glsl"

void flw_instanceVertex(in FlwInstance i) {
    vec4 turn = quaternionDegrees(i.axis, i.offset + flw_renderSeconds * i.speed);

    flw_vertexPos.xyz = rotateByQuaternion(flw_vertexPos.xyz - 0.5, turn) + i.position + 0.5;
    flw_vertexNormal = rotateByQuaternion(flw_vertexNormal, turn);
    flw_vertexColor *= i.color;
    flw_vertexOverlay = i.overlay;
    // Half a texel in, as transformed.vert samples the lightmap.
    flw_vertexLight = max((vec2(i.light) + 8.0) / 256.0, flw_vertexLight);
}
