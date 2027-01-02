// Copyright 2027 The Bazel Authors. All rights reserved.
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//    http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.google.devtools.build.lib.remote.common;

import static com.google.common.truth.Truth.assertThat;

import com.google.common.collect.ImmutableSet;
import com.google.devtools.build.lib.clock.BlazeClock;
import com.google.devtools.build.lib.profiler.Profiler;
import com.google.devtools.build.lib.profiler.ProfilerTask;
import com.google.devtools.build.lib.vfs.DigestHashFunction;
import com.google.devtools.build.lib.vfs.FileSystemUtils;
import com.google.devtools.build.lib.vfs.JavaIoFileSystem;
import com.google.devtools.build.lib.vfs.Path;
import java.util.UUID;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class LazyFileInputStreamTest {
  @Rule public final TemporaryFolder tmp = new TemporaryFolder();

  @Test
  public void getChannel_nullWhileProfilingReads() throws Exception {
    Path file =
        new JavaIoFileSystem(DigestHashFunction.SHA256).getPath(tmp.newFile().getAbsolutePath());
    FileSystemUtils.writeContent(file, new byte[] {'a', 'b'});
    try (LazyFileInputStream in = new LazyFileInputStream(file)) {
      assertThat(in.getChannel()).isNotNull();
    }

    Profiler profiler = Profiler.instance();
    profiler.start(
        ImmutableSet.of(ProfilerTask.VFS_READ),
        /* stream= */ null,
        /* format= */ null,
        "dummy_output_base",
        UUID.randomUUID(),
        /* recordAllDurations= */ false,
        BlazeClock.instance(),
        BlazeClock.nanoTime(),
        /* slimProfile= */ false,
        /* slimProfileSizeLimit= */ -1,
        /* includePrimaryOutput= */ false,
        /* includeTargetLabel= */ false,
        /* includeConfiguration= */ false,
        /* collectTaskHistograms= */ false);
    try (LazyFileInputStream in = new LazyFileInputStream(file)) {
      assertThat(in.getChannel()).isNull();
      assertThat(in.readAllBytes()).isEqualTo(new byte[] {'a', 'b'});
    } finally {
      profiler.stop();
    }
  }
}
