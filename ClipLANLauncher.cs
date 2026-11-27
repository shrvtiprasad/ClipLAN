using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

class ClipLANLauncher
{
    [STAThread]
    static void Main()
    {
        try
        {
            // Find Java executable (javaw.exe)
            string javaw = FindJavaw();

            // Prepare directory in user Temp for the application jar
            string tempDir = Path.Combine(Path.GetTempPath(), "ClipLAN_App");
            if (!Directory.Exists(tempDir))
            {
                Directory.CreateDirectory(tempDir);
            }

            string jarPath = Path.Combine(tempDir, "ClipLAN.jar");

            // Extract the embedded resource JAR
            using (Stream stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("ClipLAN.jar"))
            {
                if (stream != null)
                {
                    using (FileStream fileStream = new FileStream(jarPath, FileMode.Create, FileAccess.Write))
                    {
                        stream.CopyTo(fileStream);
                    }
                }
                else if (File.Exists("ClipLAN.jar"))
                {
                    jarPath = Path.GetFullPath("ClipLAN.jar");
                }
            }

            // Launch javaw.exe with the JAR
            ProcessStartInfo psi = new ProcessStartInfo();
            psi.FileName = javaw;
            psi.Arguments = "-jar \"" + jarPath + "\"";
            psi.WorkingDirectory = AppDomain.CurrentDomain.BaseDirectory; // Save history.txt in user's working folder
            psi.UseShellExecute = false;
            psi.CreateNoWindow = true;

            Process proc = Process.Start(psi);
            if (proc == null)
            {
                ShowJavaMissing();
            }
        }
        catch (System.ComponentModel.Win32Exception)
        {
            ShowJavaMissing();
        }
        catch (Exception ex)
        {
            MessageBox.Show("Could not launch ClipLAN:\n" + ex.Message, "ClipLAN Launch Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    static void ShowJavaMissing()
    {
        MessageBox.Show(
            "ClipLAN requires Java 21 (or Java 17+) to run.\n\n" +
            "Java runtime was not detected on this computer.\n" +
            "Please install Java (JDK/JRE) and try again.\n\n" +
            "Free Download: https://adoptium.net/ or https://www.oracle.com/java/",
            "Java Not Found - ClipLAN",
            MessageBoxButtons.OK,
            MessageBoxIcon.Warning
        );
    }

    static string FindJavaw()
    {
        // 1. Check JAVA_HOME
        string javaHome = Environment.GetEnvironmentVariable("JAVA_HOME");
        if (!string.IsNullOrEmpty(javaHome))
        {
            string candidate = Path.Combine(javaHome, "bin", "javaw.exe");
            if (File.Exists(candidate)) return candidate;
        }

        // 2. Check PATH for javaw.exe or java.exe
        string pathEnv = Environment.GetEnvironmentVariable("PATH");
        if (!string.IsNullOrEmpty(pathEnv))
        {
            foreach (string p in pathEnv.Split(';'))
            {
                string trimmed = p.Trim();
                if (!string.IsNullOrEmpty(trimmed))
                {
                    string candidate = Path.Combine(trimmed, "javaw.exe");
                    if (File.Exists(candidate)) return candidate;

                    candidate = Path.Combine(trimmed, "java.exe");
                    if (File.Exists(candidate))
                    {
                        string wCandidate = Path.Combine(trimmed, "javaw.exe");
                        if (File.Exists(wCandidate)) return wCandidate;
                        return candidate;
                    }
                }
            }
        }

        // 3. Check AppData Local Programs (common modern installer path, e.g. Adoptium Temurin)
        string localAppData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
        string userPrograms = Path.Combine(localAppData, "Programs");
        if (Directory.Exists(userPrograms))
        {
            try
            {
                string[] matches = Directory.GetFiles(userPrograms, "javaw.exe", SearchOption.AllDirectories);
                if (matches.Length > 0) return matches[0];
            }
            catch { }
        }

        // 4. Search standard Windows Program Files for installed Java
        string[] commonPaths = new string[]
        {
            Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),
            Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86)
        };

        foreach (string basePath in commonPaths)
        {
            if (Directory.Exists(basePath))
            {
                try
                {
                    string[] matches = Directory.GetFiles(basePath, "javaw.exe", SearchOption.AllDirectories);
                    if (matches.Length > 0) return matches[0];
                }
                catch { }
            }
        }

        return "javaw.exe";
    }
}
