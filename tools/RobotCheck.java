import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Checks the robot code: it builds, its tests pass, and the robot program runs in simulation
 * without crashing. Start it with "./check" (or ".\check" on Windows), not directly.
 *
 * <p>This is a stand-alone tool. It is not part of the robot program and is never deployed.
 *
 * <p>Exit codes: 0 = pass, 1 = the code has a problem, 2 = the check itself could not finish.
 */
public class RobotCheck {
  // ---- Season settings. These are the lines to review for a new WPILib year. ----
  static final String SIM_TASK = "simulateExternalJavaRelease";
  static final Path NATIVE_LIBS = Path.of("build", "jni", "release");
  static final String STARTED_MESSAGE = "Robot program startup complete";
  static final Path GENERATED_FILE = Path.of("src/main/java/frc/robot/BuildConstants.java");
  static final String DISABLED = "\">enabled\":false,\">autonomous\":false";
  static final String AUTO = "\">enabled\":true,\">autonomous\":true";
  static final String TELEOP = "\">enabled\":true,\">autonomous\":false";
  // Changes the build for this run only, so build.gradle stays as it is: adds the simulation's
  // remote control, and turns off the formatter, because a check must not edit the code.
  static final String GRADLE_ADDITIONS =
      "allprojects { afterEvaluate { p ->\n"
          + "  def wpi = p.extensions.findByName('wpi')\n"
          + "  if (wpi != null) wpi.sim.addWebsocketsServer().defaultEnabled = true\n"
          + "  p.tasks.matching { it.name.startsWith('spotless') }.all { enabled = false }\n"
          + "} }\n";

  static final int BUILD_LIMIT_SECONDS = 20 * 60; // The first run downloads every library.
  static final int STARTUP_LIMIT_SECONDS = 90;
  static final int MODE_SECONDS = 4;
  static final int NETWORK_TABLES_PORT = 5810;

  static final Path ROOT = Path.of("").toAbsolutePath();
  static final Path LOGS = ROOT.resolve("build").resolve("check");
  static final boolean WINDOWS = System.getProperty("os.name").startsWith("Windows");

  static final List<String> report = new ArrayList<>();
  static final Set<String> warnings = new LinkedHashSet<>();
  static final List<Process> running = new ArrayList<>();
  static byte[] generatedFileBefore;
  static boolean problemInCode = false;
  static String firstProblem; // The first file and line to look at, such as "src/Arm.java, line 7".

  /** Thrown when the check cannot finish for a reason that is not the student's code. */
  static class CannotCheck extends Exception {
    final String whatToDo;

    CannotCheck(String reason, String whatToDo) {
      super(reason);
      this.whatToDo = whatToDo;
    }
  }

  public static void main(String[] args) {
    Runtime.getRuntime().addShutdownHook(new Thread(RobotCheck::cleanUp));
    int exitCode;
    try {
      Files.createDirectories(LOGS);
      Files.deleteIfExists(LOGS.resolve("build.log"));
      Files.deleteIfExists(LOGS.resolve("simulation.log"));
      Files.deleteIfExists(LOGS.resolve("stuck.log"));
      Files.deleteIfExists(LOGS.resolve("result.json"));
      if (Files.exists(GENERATED_FILE)) {
        generatedFileBefore = Files.readAllBytes(GENERATED_FILE);
      }
      if (portInUse(NETWORK_TABLES_PORT)) {
        throw new CannotCheck(
            "A robot simulation is already running on this computer.",
            "Stop the simulation, then run the check again.");
      }
      if (buildAndTest()) {
        simulate();
      }
      exitCode = problemInCode ? 1 : 0;
      report.add(0, problemInCode ? "RESULT: FAIL" : "RESULT: PASS");
      if (problemInCode) {
        report.add("");
        report.add("Fix the first problem listed, then run the check again.");
        report.add("To get help from an AI assistant, paste it this whole summary.");
      }
    } catch (CannotCheck e) {
      exitCode = 2;
      report.add(0, "RESULT: COULD NOT CHECK");
      report.add(e.getMessage());
      report.add("What to do: " + e.whatToDo);
    } catch (Exception e) {
      exitCode = 2;
      report.add(0, "RESULT: COULD NOT CHECK");
      report.add("The check itself stopped with an error: " + e);
      report.add("What to do: run it again. If it repeats, show this to a mentor.");
    }
    printReport();
    writeResult(exitCode);
    System.exit(exitCode);
  }

  // ---------------------------------------------------------------- build and tests

  /** Returns true if there is a robot program to simulate. */
  static boolean buildAndTest() throws Exception {
    System.out.println("Building and testing. The first time on a computer takes several minutes.");
    Path additions = LOGS.resolve("check.init.gradle");
    Files.writeString(additions, GRADLE_ADDITIONS);

    List<String> command = new ArrayList<>();
    if (WINDOWS) {
      command.addAll(List.of("cmd", "/c", "gradlew.bat"));
    } else {
      command.addAll(List.of("sh", "gradlew"));
    }
    command.addAll(
        List.of(
            "--no-daemon",
            "--console=plain",
            "--continue",
            "-Dfile.encoding=UTF-8",
            "--init-script",
            additions.toString(),
            SIM_TASK,
            "test"));
    Path log = LOGS.resolve("build.log");
    Process gradle = start(command, log, Map.of());
    boolean finished = gradle.waitFor(BUILD_LIMIT_SECONDS, TimeUnit.SECONDS);
    if (!finished) {
      stop(gradle);
      throw new CannotCheck(
          "The build took longer than " + BUILD_LIMIT_SECONDS / 60 + " minutes.",
          "Check the internet connection, then run the check again.");
    }

    List<String> lines = readLog(log);
    String text = String.join("\n", lines);
    boolean testsFailed = text.contains("Execution failed for task ':test'");
    boolean built = !text.contains("> Task :" + SIM_TASK + " FAILED") && ranTask(lines, SIM_TASK);

    if (built) {
      report.add("[ok]   Build: the code compiles.");
    } else {
      explainBuildFailure(lines, text);
    }
    if (testsFailed) {
      problemInCode = true;
      report.add("[FAIL] Tests: at least one test did not pass.");
      List<String> failed =
          lines.stream().filter(l -> l.contains(" > ") && l.endsWith(" FAILED")).toList();
      failed.stream()
          .filter(l -> !l.startsWith("> Task"))
          .limit(5)
          .forEach(l -> report.add("         " + l.replace(" FAILED", "").trim()));
      report.add("       What to do: the change may have broken something that used to work.");
    } else if (built) {
      if (gradle.exitValue() != 0) {
        explainBuildFailure(lines, text);
        return false;
      }
      int tests = countTests();
      report.add(
          tests == 0
              ? "[ok]   Tests: none are written yet, so nothing was tested here."
              : "[ok]   Tests: all passed (" + tests + ").");
    }
    return built;
  }

  static int countTests() throws IOException {
    Path results = Path.of("build", "test-results", "test");
    if (!Files.isDirectory(results)) {
      return 0;
    }
    int count = 0;
    try (Stream<Path> files = Files.list(results)) {
      for (Path file : files.filter(f -> f.toString().endsWith(".xml")).toList()) {
        Matcher m =
            Pattern.compile("<testsuite [^>]*?tests=\"(\\d+)\"").matcher(Files.readString(file));
        count += m.find() ? Integer.parseInt(m.group(1)) : 0;
      }
    }
    return count;
  }

  static boolean ranTask(List<String> lines, String task) {
    return lines.stream().anyMatch(l -> l.startsWith("> Task :" + task));
  }

  static void explainBuildFailure(List<String> lines, String text) throws CannotCheck {
    Pattern compileError = Pattern.compile("^(.+\\.java):(\\d+): error: (.*)$");
    Set<String> errors = new LinkedHashSet<>(); // Gradle prints each error twice.
    for (int i = 0; i < lines.size(); i++) {
      Matcher m = compileError.matcher(lines.get(i));
      if (m.matches()) {
        String code = i + 1 < lines.size() ? lines.get(i + 1).trim() : "";
        String where = relative(m.group(1).trim()) + ", line " + m.group(2);
        errors.add(where + ": " + m.group(3) + "\n             " + code);
      }
    }
    if (text.contains("Execution failed for task ':compile") && !errors.isEmpty()) {
      problemInCode = true;
      report.add("[FAIL] Build: the code does not compile, so the robot cannot run it.");
      firstProblem = errors.iterator().next().replaceFirst("(?s), line (\\d+): .*", ", line $1");
      errors.stream().limit(3).forEach(e -> report.add("         " + e));
      if (errors.size() > 3) {
        report.add("         ...and " + (errors.size() - 3) + " more, often from the same cause.");
      }
      report.add("[skip] Simulation: not run, because there is no program to run.");
      return;
    }
    if (Pattern.compile(
            "Could not resolve|Could not (GET|HEAD|download)|Could not find .+:.+:"
                + "|UnknownHostException|ConnectException|SocketTimeoutException"
                + "|Unable to tunnel")
        .matcher(text)
        .find()) {
      throw new CannotCheck(
          "A library could not be downloaded. This is probably not a mistake in the robot code.",
          "Check the internet connection and try again in a few minutes. If it still fails, show a"
              + " mentor. A library may have been removed from its website.");
    }
    int at = lines.indexOf("* What went wrong:");
    if (at < 0 || text.contains("OutOfMemoryError") || text.contains("insufficient memory")) {
      // Gradle explains every problem it finds in the code. Without that, it never got that far.
      throw new CannotCheck(
          "The build tool could not start, or was stopped before it finished. This is probably not"
              + " a mistake in the robot code.",
          "Wait a minute and run the check again. If it repeats, show this to a mentor.");
    }
    if (text.contains("Could not set file mode") || text.contains("AccessDeniedException")) {
      throw new CannotCheck(
          "The build could not replace some old files. This is not a mistake in the robot code.",
          "In CodeRunner, use the Check button, which fixes this. Otherwise delete the folder"
              + " named build, and run the check again.");
    }
    problemInCode = true;
    report.add("[FAIL] Build: the build stopped, but not at a line of Java code.");
    lines.stream().skip(at + 1).limit(4).forEach(l -> report.add("         " + l));
    report.add("       What to do: if you changed build.gradle or vendordeps, undo that first.");
  }

  // ---------------------------------------------------------------- simulation

  static void simulate() throws Exception {
    System.out.println("Starting the robot program in simulation.");
    Path libs = ROOT.resolve(NATIVE_LIBS);
    Path jar = newestJar();
    Path remote;
    try (Stream<Path> files = Files.list(libs)) {
      remote =
          files
              .filter(f -> f.getFileName().toString().contains("halsim_ws_server"))
              .filter(f -> f.toString().matches(".*\\.(so|dll|dylib)"))
              .findFirst()
              .orElseThrow(() -> new IOException("simulation remote control not found"));
    }
    int port = freePort();
    String oldPath = System.getenv(WINDOWS ? "Path" : "LD_LIBRARY_PATH");
    String libraryPath = libs + (oldPath == null ? "" : File.pathSeparator + oldPath);
    Map<String, String> environment =
        Map.of(
            "HALSIM_EXTENSIONS",
            remote.toString(),
            "HALSIMWS_PORT",
            String.valueOf(port),
            WINDOWS ? "Path" : "LD_LIBRARY_PATH",
            libraryPath,
            "DYLD_LIBRARY_PATH",
            libs.toString());
    Path log = LOGS.resolve("simulation.log");
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    Process robot =
        start(
            List.of(java, "-Djava.library.path=" + libs, "-jar", jar.toString()), log, environment);

    boolean started =
        waitFor(
            STARTUP_LIMIT_SECONDS,
            () ->
                !robot.isAlive()
                    || crashed(log)
                    || readLog(log).toString().contains(STARTED_MESSAGE));
    if (hasStopped(robot, log)) {
      stopIfKilled(robot, log);
      explainCrash(log, "while starting up");
      return;
    }
    if (!started) {
      String stuckAt = whereStuck(robot);
      stop(robot);
      problemInCode = true;
      report.add("[FAIL] Simulation: the robot program never finished starting.");
      report.add("       It was still not ready after " + STARTUP_LIMIT_SECONDS + " seconds.");
      if (stuckAt != null) {
        firstProblem = stuckAt;
        report.add("       Stuck at: " + stuckAt);
      }
      report.add("       What to do: look for a loop or a wait that never ends in startup code.");
      return;
    }
    report.add("[ok]   Simulation: the robot program starts.");

    DriverStation station = new DriverStation(port);
    try {
      if (runMode(robot, log, station, DISABLED, "disabled", 1)
          && runMode(robot, log, station, AUTO, "auto", MODE_SECONDS)) {
        runMode(robot, log, station, TELEOP, "teleop", MODE_SECONDS);
      }
    } finally {
      station.close();
      stop(robot);
    }
    findWarnings(readLog(log));
  }

  /** Asks Java what the robot program is doing right now. Returns null if it cannot tell. */
  static String whereStuck(Process robot) throws Exception {
    Path log = LOGS.resolve("stuck.log");
    String jstack = Path.of(System.getProperty("java.home"), "bin", "jstack").toString();
    start(List.of(jstack, String.valueOf(robot.pid())), log, Map.of())
        .waitFor(20, TimeUnit.SECONDS);
    List<String> lines = readLog(log);
    for (int i = 0; i < lines.size(); i++) {
      if (lines.get(i).startsWith("\"main\"") && i + 2 < lines.size()) {
        // This is the computer's camera, not the student's change, so do not call it a failure.
        for (int j = i + 2; j < lines.size() && lines.get(j).startsWith("\t"); j++) {
          if (lines.get(j).matches(".*edu\\.wpi\\.first\\.(cscore|cameraserver)\\..*")) {
            throw new CannotCheck(
                "The robot program is stuck waiting for this computer's camera.",
                "If the computer asks to allow the camera, allow it and run the check again. This"
                    + " happens on Macs. If it repeats, use CodeRunner or let GitHub check it.");
          }
        }
        return firstTeamLine(lines, i + 2);
      }
    }
    return null;
  }

  /** Runs one mode for a few seconds. Returns false if the robot program crashed. */
  static boolean runMode(
      Process robot, Path log, DriverStation station, String mode, String name, int seconds)
      throws Exception {
    station.set(mode);
    waitFor(seconds, () -> hasStopped(robot, log));
    if (hasStopped(robot, log)) {
      stopIfKilled(robot, log);
      explainCrash(log, name.equals("disabled") ? "just after starting" : "in " + name);
      return false;
    }
    if (!station.confirmed(mode)) {
      throw new CannotCheck(
          "The simulation did not switch to " + name + ".",
          "Run the check again. If it repeats, show this to a mentor.");
    }
    if (!name.equals("disabled")) {
      report.add(
          "[ok]   Simulation: " + name + " ran for " + seconds + " seconds without crashing.");
    }
    return true;
  }

  static boolean crashed(Path log) {
    return readLog(log).stream().anyMatch(l -> l.contains("The robot program quit unexpectedly"));
  }

  // The exit code is no help here: WPILib exits with 0, "success", even after a crash.
  static boolean hasStopped(Process robot, Path log) {
    return !robot.isAlive() || crashed(log);
  }

  /** The computer ends programs when memory runs out. That is not a crash in the robot code. */
  static void stopIfKilled(Process robot, Path log) throws CannotCheck {
    int killed = 137; // What Linux and Mac report for a program ended from outside.
    if (!robot.isAlive() && robot.exitValue() == killed && !crashed(log)) {
      throw new CannotCheck(
          "The computer stopped the robot program, probably because memory ran out.",
          "Close other programs and run the check again. If it repeats, show this to a mentor.");
    }
  }

  static void explainCrash(Path log, String when) throws Exception {
    Thread.sleep(500); // Let the last lines of the crash report arrive.
    List<String> lines = readLog(log);
    problemInCode = true;
    report.add("[FAIL] Simulation: the robot program crashed " + when + ".");
    int at = -1;
    for (int i = 0; i < lines.size() && at < 0; i++) {
      if (lines.get(i).contains("Unhandled exception")) {
        at = i;
      }
    }
    if (at < 0) {
      report.add("       It stopped without saying why. The last lines it printed were:");
      lines.stream().skip(Math.max(0, lines.size() - 5)).forEach(l -> report.add("         " + l));
      return;
    }
    Matcher reason = Pattern.compile("([\\w.$]+(Exception|Error))(: .*)?$").matcher(lines.get(at));
    report.add(
        "         "
            + (reason.find()
                ? reason.group(1).replaceAll("^.*\\.", "")
                    + (reason.group(3) == null ? "" : reason.group(3))
                : lines.get(at)));
    String where = firstTeamLine(lines, at);
    if (where != null) {
      firstProblem = where;
      report.add("       Where: " + where);
    }
    report.add("       What to do: start at that line. The robot would crash the same way.");
    findWarnings(lines.subList(0, at));
  }

  /** Finds the first line of our own code in the error report that starts at the given line. */
  static String firstTeamLine(List<String> lines, int start) {
    Pattern frame = Pattern.compile("\\bat (frc\\.[\\w.$]+)\\.[\\w$<>]+\\((\\w+\\.java):(\\d+)\\)");
    for (int i = start; i < lines.size() && (i == start || lines.get(i).startsWith("\t")); i++) {
      Matcher m = frame.matcher(lines.get(i));
      if (m.find()) {
        String folder = m.group(1).replaceAll("\\.\\w+(\\$.*)?$", "").replace('.', '/');
        return "src/main/java/" + folder + "/" + m.group(2) + ", line " + m.group(3);
      }
    }
    return null;
  }

  /** Collects errors that the robot program reported without crashing. */
  static void findWarnings(List<String> lines) {
    Pattern message = Pattern.compile("^(Error|Warning) at ([\\w./$<>]+)\\(.*?\\): (.*)$");
    for (int i = 0; i < lines.size(); i++) {
      Matcher m = message.matcher(lines.get(i));
      boolean fromAuto = m.matches() && m.group(2).startsWith("com.pathplanner");
      if (m.matches() && (m.group(1).equals("Error") || fromAuto)) {
        String where = firstTeamLine(lines, i);
        String said = m.group(3).replace(ROOT + File.separator, "");
        warnings.add(said + (where == null ? "" : " (from " + where + ")"));
      }
    }
  }

  /** Plays the part of the Driver Station, through the simulation's web connection. */
  static class DriverStation implements WebSocket.Listener {
    private final WebSocket socket;
    private final Thread sender;
    private final StringBuilder partial = new StringBuilder();
    private volatile String mode = DISABLED;
    private volatile boolean open = true;
    private volatile String enabledSeen = "";
    private volatile String autoSeen = "";

    DriverStation(int port) throws Exception {
      socket =
          HttpClient.newBuilder()
              .proxy(HttpClient.Builder.NO_PROXY)
              .build()
              .newWebSocketBuilder()
              .buildAsync(URI.create("ws://127.0.0.1:" + port + "/wpilibws"), this)
              .get(15, TimeUnit.SECONDS);
      sender = new Thread(this::keepSending);
      sender.setDaemon(true);
      sender.start();
    }

    // The robot disables itself if the Driver Station goes quiet, so repeat like a real one does.
    private void keepSending() {
      try {
        while (open) {
          String data = "\">ds\":true," + mode + ",\">new_data\":true";
          String text = "{\"type\":\"DriverStation\",\"device\":\"\",\"data\":{" + data + "}}";
          socket.sendText(text, true).get(5, TimeUnit.SECONDS);
          Thread.sleep(20);
        }
      } catch (Exception e) {
        open = false; // The robot program stopped. The main thread notices and reports it.
      }
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
      partial.append(data);
      if (last) {
        String text = partial.toString();
        partial.setLength(0);
        if (text.contains("\"DriverStation\"")) {
          enabledSeen = valueOf(text, ">enabled", enabledSeen);
          autoSeen = valueOf(text, ">autonomous", autoSeen);
        }
      }
      ws.request(1);
      return null;
    }

    private static String valueOf(String text, String key, String otherwise) {
      Matcher m = Pattern.compile("\"" + key + "\":\\s*(true|false)").matcher(text);
      return m.find() ? m.group(1) : otherwise;
    }

    void set(String newMode) {
      mode = newMode;
    }

    /** True if the simulation reported back that it is in this mode. */
    boolean confirmed(String wanted) {
      return enabledSeen.equals(valueOf(wanted, ">enabled", ""))
          && (wanted.equals(DISABLED) || autoSeen.equals(valueOf(wanted, ">autonomous", "")));
    }

    void close() {
      open = false;
      socket.abort();
    }
  }

  // ---------------------------------------------------------------- helpers

  static Process start(List<String> command, Path log, Map<String, String> environment)
      throws IOException {
    ProcessBuilder builder = new ProcessBuilder(command).directory(ROOT.toFile());
    builder.environment().putAll(environment);
    builder.redirectErrorStream(true).redirectOutput(log.toFile());
    Process process = builder.start();
    running.add(process);
    return process;
  }

  static void stop(Process process) {
    List<ProcessHandle> children = process.descendants().toList();
    process.destroyForcibly();
    children.forEach(ProcessHandle::destroyForcibly);
    try {
      process.waitFor(10, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** Runs however the check ends, including Ctrl+C. */
  static void cleanUp() {
    running.stream().filter(Process::isAlive).forEach(RobotCheck::stop);
    if (generatedFileBefore != null) {
      try {
        Files.write(GENERATED_FILE, generatedFileBefore);
      } catch (IOException e) {
        System.out.println("Could not put back " + GENERATED_FILE + ": " + e);
      }
    }
  }

  static boolean waitFor(int seconds, BooleanSupplier done) throws InterruptedException {
    long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
    while (System.nanoTime() < end) {
      if (done.getAsBoolean()) {
        return true;
      }
      Thread.sleep(100);
    }
    return done.getAsBoolean();
  }

  static List<String> readLog(Path log) {
    try {
      return new String(Files.readAllBytes(log), StandardCharsets.UTF_8).lines().toList();
    } catch (IOException e) {
      return List.of();
    }
  }

  static Path newestJar() throws IOException {
    try (Stream<Path> files = Files.list(ROOT.resolve("build").resolve("libs"))) {
      return files
          .filter(f -> f.toString().endsWith(".jar"))
          .filter(f -> !f.toString().matches(".*-(sources|javadoc)\\.jar"))
          .max(Comparator.comparingLong(f -> f.toFile().lastModified()))
          .orElseThrow(() -> new IOException("the build made no robot program"));
    }
  }

  static boolean portInUse(int port) {
    try (Socket socket = new Socket()) {
      socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 500);
      return true;
    } catch (IOException e) {
      return false;
    }
  }

  static int freePort() throws IOException {
    try (ServerSocket socket = new ServerSocket(0)) {
      return socket.getLocalPort();
    }
  }

  static String relative(String file) {
    return file.replace(ROOT + File.separator, "").replace('\\', '/');
  }

  /** The same result for other programs to read, such as the Check button in CodeRunner. */
  static void writeResult(int exitCode) {
    List<String> names = List.of("pass", "fail", "could-not-check");
    Matcher place =
        Pattern.compile("(.+), line (\\d+)").matcher(firstProblem == null ? "" : firstProblem);
    boolean known = problemInCode && place.matches();
    String json =
        "{\n  \"version\": 1,\n  \"result\": "
            + quote(names.get(exitCode))
            + ",\n  \"file\": "
            + (known ? quote(place.group(1)) : "null")
            + ",\n  \"line\": "
            + (known ? place.group(2) : "null")
            + ",\n  \"summary\": "
            + quote(String.join("\n", report))
            + "\n}\n";
    try {
      Files.writeString(LOGS.resolve("result.json"), json);
    } catch (IOException e) {
      System.out.println("Could not write build/check/result.json: " + e);
    }
  }

  static String quote(String text) {
    StringBuilder out = new StringBuilder("\"");
    for (char c : text.toCharArray()) {
      if (c == '"' || c == '\\') {
        out.append('\\').append(c);
      } else if (c < ' ') {
        out.append(String.format("\\u%04x", (int) c));
      } else {
        out.append(c);
      }
    }
    return out.append('"').toString();
  }

  static void printReport() {
    if (!warnings.isEmpty()) {
      report.add("");
      report.add("Warnings. These did not crash the robot, but something may not work:");
      warnings.stream().limit(8).forEach(w -> report.add("  - " + w));
      if (warnings.size() > 8) {
        report.add("  - ...and " + (warnings.size() - 8) + " more in the log.");
      }
    }
    report.add("");
    if (report.get(0).endsWith("PASS")) {
      report.add("A pass means the code builds and runs. It does not prove the robot behaves");
      report.add("correctly, so still test it on the robot.");
    }
    report.add("Full logs are in the folder build/check.");

    String line = "=".repeat(74);
    System.out.println("\n" + line);
    report.forEach(System.out::println);
    System.out.println(line);

    // On GitHub, also show the summary on the run's own page.
    String page = System.getenv("GITHUB_STEP_SUMMARY");
    if (page != null) {
      String text = "```text\n" + String.join("\n", report) + "\n```\n";
      try {
        Files.writeString(
            Path.of(page), text, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (IOException e) {
        System.out.println("Could not write the GitHub summary: " + e);
      }
    }
  }
}
