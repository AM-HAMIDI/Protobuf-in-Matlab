function test_protobuf(jarPath, classesPath)
  % End-to-end test of the generated wrappers for examples/protos.
  % Uses javaMethod so the same file runs in MATLAB and GNU Octave.
  % Without arguments, the classes must already be on the class path.
  if nargin > 0
    javaaddpath(jarPath);
    javaaddpath(classesPath);
  end

  animals = 'example.animal.ProtoBuilder';
  builder = javaMethod('AnimalBuilder', animals);
  builder.setName('horse');
  builder.setAge(20);
  builder.setDiet(javaMethod('getDiet_CARNIVORE', animals));
  animal = builder.build();

  copy = javaMethod('parseAnimalFrom', animals, animal.toByteArray());
  check(strcmp(char(copy.getName()), 'horse'), 'string field');
  check(copy.getAge() == 20, 'int field');
  check(javaMethod('getDietNumber', animals, copy.getDiet()) == 1, 'enum field');

  filePath = [tempname(), '.bin'];
  stream = javaObject('java.io.FileOutputStream', filePath);
  animal.writeTo(stream);
  stream.close();
  fromFile = javaMethod('parseAnimalFrom', animals, filePath);
  delete(filePath);
  check(fromFile.getAge() == 20, 'file round trip');

  library = 'example.library.ProtoBuilder';
  author = javaMethod('AuthorBuilder', library);
  author.setName('Ada');
  book = javaMethod('BookBuilder', library);
  book.setTitle('Notes');
  book.addAuthors(author.build());
  shelf = javaMethod('LibraryBuilder', library);
  shelf.addBooks(book.build());
  built = shelf.build();
  parsed = javaMethod('parseLibraryFrom', library, built.toByteArray());
  check(parsed.getBooksCount() == 1, 'repeated field');
  check(strcmp(char(parsed.getBooks(0).getAuthors(0).getName()), 'Ada'), 'nested message');

  disp('All MATLAB/Octave tests passed.');
end

function check(condition, name)
  if ~condition
    error('Test failed: %s', name);
  end
end
