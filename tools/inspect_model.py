"""Print input/output tensor shapes of an ONNX separation model.

Usage:  pip install onnx && python tools/inspect_model.py vocals.onnx

For MDX-Net style models the input is [batch, 4, dim_f, dim_t]; copy dim_f and
dim_t into app/src/main/assets/models/model.json. n_fft and hop come from the
model's source/parameter file (UVR calls them n_fft and hop_length).
"""
import sys

import onnx


def dims(t):
    return [d.dim_value if d.dim_value else d.dim_param for d in t.type.tensor_type.shape.dim]


m = onnx.load(sys.argv[1])
for kind, tensors in (("input", m.graph.input), ("output", m.graph.output)):
    for t in tensors:
        print(kind, t.name, dims(t))
