using System;
using System.Diagnostics;
using System.IO;
using System.Text;
using System.Windows.Forms;

internal static class Launcher {
    [STAThread]
    static void Main() {
        try {
            string root = AppDomain.CurrentDomain.BaseDirectory;
            string java = Path.Combine(root, "runtime", "bin", "java.exe");
            if (!File.Exists(java) || !File.Exists(Path.Combine(root, "app", "Daftar.jar")) || !File.Exists(Path.Combine(root, "app", "lib", "hsqldb.jar")))
                throw new FileNotFoundException("Daftari installation is incomplete. Please reinstall the application.");
            string logFolder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "DaftariLauncher");
            Directory.CreateDirectory(logFolder);
            string log = Path.Combine(logFolder, "startup-" + Process.GetCurrentProcess().Id + ".log");
            var start = new ProcessStartInfo {
                FileName = java,
                Arguments = "-Djpackage.app-version=3.1.3 -cp \"app\\Daftar.jar;app\\lib\\hsqldb.jar\" daftar.App",
                WorkingDirectory = root,
                UseShellExecute = false,
                CreateNoWindow = true,
                RedirectStandardError = true,
                RedirectStandardOutput = true
            };
            using (var p = new Process { StartInfo = start })
            using (var writer = new StreamWriter(log, false, Encoding.UTF8)) {
                writer.AutoFlush = true;
                object sync = new object();
                p.OutputDataReceived += (s,e) => { if(e.Data != null) lock(sync) writer.WriteLine(e.Data); };
                p.ErrorDataReceived += (s,e) => { if(e.Data != null) lock(sync) writer.WriteLine(e.Data); };
                p.Start();
                p.BeginOutputReadLine();
                p.BeginErrorReadLine();
                p.WaitForExit();
                if (p.ExitCode != 0) MessageBox.Show("Daftari exited with code " + p.ExitCode + ".\nDiagnostic log: " + log, "Daftari", MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        } catch (Exception e) {
            MessageBox.Show(e.Message, "Daftari", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}
