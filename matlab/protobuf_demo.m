% Build, serialize and parse a message from the bundled example protos.

packageDir = fileparts(which('protobuf_load'));
protobuf_load(fullfile(packageDir, 'examples', 'protos'), fullfile(tempdir, 'protobuf_demo'));

builder = example.animal.ProtoBuilder.AnimalBuilder();
builder.setName('horse');
builder.setAge(20);
builder.setDiet(example.animal.ProtoBuilder.getDiet_HERBIVORE());
animal = builder.build();

bytes = animal.toByteArray();
copy = example.animal.ProtoBuilder.parseAnimalFrom(bytes);
fprintf('%s is %d years old (%d bytes)\n', char(copy.getName()), copy.getAge(), numel(bytes));
