using System;
using System.Linq;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Helpers;

namespace OpenStream.Pages;

public sealed partial class PersonPage : Page
{
    private bool _active;

    public PersonPage()
    {
        InitializeComponent();
    }

    protected override void OnNavigatedTo(NavigationEventArgs args)
    {
        base.OnNavigatedTo(args);
        _active = true;
        if (args.Parameter is int id && id > 0)
        {
            _ = LoadAsync(id);
        }
        else
        {
            Error.Show("No person selected", "This page did not receive a person.", "\uE77B", "Go home", () => Navigator.Go(typeof(HomePage)));
        }
    }

    protected override void OnNavigatedFrom(NavigationEventArgs args)
    {
        base.OnNavigatedFrom(args);
        _active = false;
    }

    private async Task LoadAsync(int id)
    {
        SkeletonHost.Content = Skeletons.Details();
        SkeletonHost.Visibility = Visibility.Visible;
        MainPanel.Visibility = Visibility.Collapsed;
        Error.Visibility = Visibility.Collapsed;

        try
        {
            var person = await App.Tmdb.GetPersonAsync(id);
            if (!_active)
            {
                return;
            }

            NameText.Text = person.Name;
            Art.SetPixels(ProfileImage, 190);
            Art.SetSource(ProfileImage, person.ProfileUrl);
            LifetimeText.Text = person.LifetimeText ?? "";
            LifetimeText.Visibility = string.IsNullOrWhiteSpace(person.LifetimeText) ? Visibility.Collapsed : Visibility.Visible;
            PlaceText.Text = string.IsNullOrWhiteSpace(person.PlaceOfBirth) ? "" : person.PlaceOfBirth;
            PlaceText.Visibility = string.IsNullOrWhiteSpace(person.PlaceOfBirth) ? Visibility.Collapsed : Visibility.Visible;
            DepartmentText.Text = string.IsNullOrWhiteSpace(person.KnownForDepartment) ? "" : "Known for " + person.KnownForDepartment;
            DepartmentText.Visibility = string.IsNullOrWhiteSpace(person.KnownForDepartment) ? Visibility.Collapsed : Visibility.Visible;
            BiographyText.Text = string.IsNullOrWhiteSpace(person.Biography) ? "No biography yet." : person.Biography;

            var credits = person.Credits
                .Where(credit => !string.IsNullOrWhiteSpace(credit.Media.PosterPath))
                .Select(credit => new ShelfCard(credit.Media, ShelfStyle.Poster))
                .ToArray();
            CreditsGrid.ItemsSource = credits;
            CreditsSection.Visibility = credits.Length > 0 ? Visibility.Visible : Visibility.Collapsed;

            SkeletonHost.Visibility = Visibility.Collapsed;
            MainPanel.Visibility = Visibility.Visible;
        }
        catch (Exception error)
        {
            if (!_active)
            {
                return;
            }

            SkeletonHost.Visibility = Visibility.Collapsed;
            MainPanel.Visibility = Visibility.Collapsed;
            Error.ShowError(error, () => _ = LoadAsync(id));
        }
    }

    private void OnCreditClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is ShelfCard card)
        {
            Navigator.OpenMedia(card.Media);
        }
    }

    /// <summary>The portrait shrinks, then sits above the name on a narrow window, so the
    /// biography and the credits keep the full width.</summary>
    private void OnPageSizeChanged(object sender, SizeChangedEventArgs args)
    {
        var width = args.NewSize.Width;
        if (width <= 0)
        {
            return;
        }

        var narrow = width < 860;
        var tight = width < 620;

        var portrait = narrow ? 140.0 : 190.0;
        MainPanel.Margin = narrow ? new Thickness(24, 20, 24, 32) : new Thickness(36, 24, 36, 40);
        ProfileColumn.Width = new GridLength(portrait);
        ProfileFrame.Width = portrait;
        ProfileFrame.Height = portrait;
        ProfileFrame.CornerRadius = new CornerRadius(portrait / 2);

        // Stacked, the text spans both columns so it gets the whole page; in one column it
        // would be squeezed into the portrait's width.
        Grid.SetColumn(ProfileText, tight ? 0 : 1);
        Grid.SetRow(ProfileText, tight ? 1 : 0);
        Grid.SetColumnSpan(ProfileText, tight ? 2 : 1);
        ProfileText.Margin = tight ? new Thickness(0, 20, 0, 0) : new Thickness(0);

        ProfileGrid.ColumnSpacing = narrow ? 20 : 28;
    }
}
