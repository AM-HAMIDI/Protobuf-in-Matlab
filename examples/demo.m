% Build, serialize and parse a protobuf message from MATLAB.
%
% First run, from the repository root:
%   ./scripts/build.sh protobuf-java-3.21.12.jar examples/protos
% then run this script from the repository root.

javaaddpath({fullfile(pwd, 'protobuf-java-3.21.12.jar'), fullfile(pwd, 'build', 'classes')});

builder = example.animal.ProtoBuilder.AnimalBuilder();
builder.setName('horse');
builder.setAge(20);
builder.setDiet(example.animal.ProtoBuilder.getDiet_HERBIVORE());
animal = builder.build();

% Round trip through a byte array.
fromBytes = example.animal.ProtoBuilder.parseAnimalFrom(animal.toByteArray());
disp(fromBytes);

% Round trip through a file.
filePath = [tempname, '.bin'];
stream = java.io.FileOutputStream(filePath);
animal.writeTo(stream);
stream.close();

fromFile = example.animal.ProtoBuilder.parseAnimalFrom(filePath);
fprintf('%s is %d years old\n', char(fromFile.getName()), fromFile.getAge());
delete(filePath);

% Nested messages are exposed directly on ProtoBuilder.
lion = example.animal.ProtoBuilder.LionBuilder().setSpeed(80).build();
fprintf('Lion speed: %d\n', lion.getSpeed());
