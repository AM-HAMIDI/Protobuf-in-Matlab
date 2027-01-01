function builders = protobuf_load(protoDir, outputDir)
  % PROTOBUF_LOAD  Make every message in a folder of .proto files usable in MATLAB.
  %
  %   protobuf_load('my_protos')
  %   protobuf_load('my_protos', 'output_folder')
  %   builders = protobuf_load(...)
  %
  %   Compiles the .proto files when they are new or changed, then puts the
  %   classes on the Java class path. Run it once per MATLAB session, and again
  %   after editing a .proto file. The default output folder is
  %   protobuf_build/<name of protoDir> in the current folder.
  %
  %   It returns the names of the generated ProtoBuilder classes.
  %
  %   Changing the Java class path clears Java variables and global variables,
  %   so call this before creating any messages.

  if nargin < 1
    error('protobuf:usage', 'Usage: protobuf_load(''folder_with_proto_files'')');
  end
  if ~usejava('jvm')
    error('protobuf:noJava', 'This MATLAB session has no Java support.');
  end
  protoDir = absolute_path(protoDir);
  if exist(protoDir, 'dir') ~= 7
    error('protobuf:notFound', 'Folder not found: %s', protoDir);
  end
  if nargin < 2
    [~, name, extension] = fileparts(protoDir);
    outputDir = fullfile(pwd, 'protobuf_build', [name, extension]);
  end
  outputDir = absolute_path(outputDir);

  packageDir = fileparts(mfilename('fullpath'));
  add_to_class_path(fullfile(packageDir, 'lib', 'protobuf-matlab.jar'));

  tool = 'protobufmatlab.tool.ProtoBuild';
  try
    classesDir = char(javaMethod('build', tool, packageDir, protoDir, outputDir));
  catch exception
    error('protobuf:buildFailed', 'Could not build %s\n%s', protoDir, exception.message);
  end

  % Replace classes of an earlier version of the same protos.
  loaded = dynamic_class_path();
  isOld = strncmp(loaded, [outputDir, filesep], numel(outputDir) + 1) & ~strcmp(loaded, classesDir);
  old = loaded(isOld);
  lastwarn('');
  for i = 1:numel(old)
    javarmpath(old{i});
  end
  add_to_class_path(classesDir);
  if ~isempty(old) && ~isempty(strfind(lastwarn(), 'class exist')) %#ok<STREMP>
    % MATLAB keeps the old classes while any object uses them. Undo, so that a retry works.
    javarmpath(classesDir);
    for i = 1:numel(old)
      javaaddpath(old{i});
    end
    error('protobuf:inUse', ['The .proto files changed, but variables still use the old classes.\n', ...
      'Run "clear variables" (this includes the automatic variable ans), then protobuf_load again.']);
  end

  names = strsplit(char(javaMethod('builders', tool, classesDir)), char(10)); %#ok<CHARTEN>
  fprintf('Protobuf classes are ready:\n');
  fprintf('  %s\n', names{:});
  if nargout > 0
    builders = names;
  end
end

function add_to_class_path(entry)
  if ~any(strcmp(entry, dynamic_class_path()))
    javaaddpath(entry);
  end
end

function entries = dynamic_class_path()
  entries = javaclasspath('-dynamic');
  if ischar(entries)
    entries = {entries};
  end
end

function result = absolute_path(path)
  % Java does not follow cd in MATLAB, so resolve relative paths here.
  file = javaObject('java.io.File', char(path));
  if ~file.isAbsolute()
    file = javaObject('java.io.File', fullfile(pwd, char(path)));
  end
  result = char(file.getCanonicalPath());
end
