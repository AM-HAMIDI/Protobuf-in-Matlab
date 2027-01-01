function install_protobuf()
  % INSTALL_PROTOBUF  Add this package to the MATLAB path, now and for later sessions.

  packageDir = fileparts(mfilename('fullpath'));
  if ~usejava('jvm')
    error('protobuf:noJava', 'This MATLAB session has no Java support.');
  end
  if exist(fullfile(packageDir, 'lib', 'protobuf-matlab.jar'), 'file') ~= 2
    error('protobuf:incomplete', ...
      'This is the source folder. Install from the protobuf-matlab zip made by scripts/package.sh.');
  end

  addpath(packageDir);
  if savepath() ~= 0
    warning('protobuf:savepath', ...
      'Could not save the path. Add this line to your startup.m:\n  addpath(''%s'')', packageDir);
  end
  fprintf('Protobuf for MATLAB is installed.\n');
  fprintf('Next: protobuf_load(''folder_with_proto_files'')\n');
end
