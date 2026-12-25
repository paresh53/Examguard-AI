using System.Windows;
using System.Windows.Input;
using System.Windows.Media;

namespace ExamGuard.SecureClient;

public partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();
        WindowStyle = WindowStyle.None;
        WindowState = WindowState.Maximized;
        Topmost = true;
        ResizeMode = ResizeMode.NoResize;
        Background = new SolidColorBrush(Color.FromRgb(11, 18, 32));
        PreviewKeyDown += OnPreviewKeyDown;
        Loaded += (_, _) => Activate();
    }

    private void OnPreviewKeyDown(object sender, KeyEventArgs e)
    {
        // Best-effort UI guard only. Windows system shortcuts require managed kiosk policy.
        if ((Keyboard.Modifiers & ModifierKeys.Alt) != 0 && e.Key == Key.F4)
            e.Handled = true;
        if ((Keyboard.Modifiers & ModifierKeys.Control) != 0 && e.Key == Key.Escape)
            e.Handled = true;
    }

    private void ExitButton_Click(object sender, RoutedEventArgs e)
    {
        MessageBox.Show("Contact the exam invigilator to end this supervised session.",
            "ExamGuard AI", MessageBoxButton.OK, MessageBoxImage.Information);
    }
}
