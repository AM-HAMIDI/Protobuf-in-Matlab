function test_package(packageDir)
  % End-to-end test of the unzipped package, in MATLAB or GNU Octave.
  addpath(packageDir);
  if ~exist('OCTAVE_VERSION', 'builtin')
    fprintf('MATLAB %s, %s\n', version(), version('-java'));
    static = javaclasspath('-static');
    fprintf('Protobuf on the static class path: %s\n', static{~cellfun(@isempty, regexpi(static, 'protobuf'))});
  end
  work = tempname();
  mkdir(work);

  protobuf_load(fullfile(packageDir, 'examples', 'protos'), fullfile(work, 'examples'));
  test_protobuf();

  % A changed .proto file must take effect without a restart.
  protos = fullfile(work, 'my protos');
  mkdir(protos);
  write_proto(protos, 'int32 before = 1;');
  names = protobuf_load(protos, fullfile(work, 'mine'));
  check(isequal(names(:), {'reload.ProtoBuilder'}), 'returned names');
  builder = javaMethod('ItemBuilder', 'reload.ProtoBuilder');
  builder.setBefore(1);
  write_proto(protos, 'int32 after = 1;');
  if ~exist('OCTAVE_VERSION', 'builtin')
    % MATLAB cannot replace classes in use. That must be an error, not a silent failure.
    identifier = '';
    try
      protobuf_load(protos, fullfile(work, 'mine'));
    catch exception
      identifier = exception.identifier;
    end
    check(strcmp(identifier, 'protobuf:inUse'), 'old classes in use');
  end
  clear builder ans % setBefore returned the builder, so ans holds it too
  protobuf_load(protos, fullfile(work, 'mine'));
  builder = javaMethod('ItemBuilder', 'reload.ProtoBuilder');
  builder.setAfter(7);
  message = builder.build();
  check(message.getAfter() == 7, 'changed proto');

  % Errors in a .proto file must reach the user.
  write_proto(protos, 'Missing x = 1;');
  text = '';
  try
    protobuf_load(protos, fullfile(work, 'mine'));
  catch exception
    text = exception.message;
  end
  check(~isempty(strfind(text, 'is not defined')), 'protoc error message'); %#ok<STREMP>

  disp('Package test passed.');
end

function write_proto(folder, field)
  file = fopen(fullfile(folder, 'item.proto'), 'w');
  fprintf(file, 'syntax = "proto3";\npackage reload;\nmessage Item { %s }\n', field);
  fclose(file);
end

function check(condition, name)
  if ~condition
    error('Test failed: %s', name);
  end
end
