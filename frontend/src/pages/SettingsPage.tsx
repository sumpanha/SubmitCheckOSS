import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import { useTheme } from '@/context/ThemeContext';
import { api, ApiError } from '@/lib/api';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function SettingsPage() {
  const { user, refreshUser } = useAuth();
  const { theme, toggleTheme } = useTheme();

  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [institution, setInstitution] = useState(user?.institution ?? '');
  const [aiConsentEnabled, setAiConsentEnabled] = useState(user?.aiConsentEnabled ?? false);
  const [aiDetectionEnabled, setAiDetectionEnabled] = useState(user?.aiDetectionEnabled ?? false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setMessage(null);
    setError(null);
    try {
      await api.updateMe({
        fullName,
        institution,
        aiConsentEnabled,
        aiDetectionEnabled,
      });
      await refreshUser();
      setMessage('Settings saved.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to save settings.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Profile &amp; Privacy Settings</h1>
        <p className="text-sm text-muted-foreground mt-1">
          Manage your profile, appearance, and strict academic data privacy controls.
        </p>
      </div>

      {message && <Alert variant="success">{message}</Alert>}
      {error && <Alert variant="error">{error}</Alert>}

      <form onSubmit={handleSave} className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>Account Profile</CardTitle>
            <CardDescription>Signed in as {user?.email}</CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="settings-name">Full name</Label>
              <Input
                id="settings-name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="settings-inst">University / Institution</Label>
              <Input
                id="settings-inst"
                value={institution}
                onChange={(e) => setInstitution(e.target.value)}
              />
            </div>
            <div className="flex items-center justify-between pt-2">
              <div>
                <p className="text-sm font-medium">Appearance</p>
                <p className="text-xs text-muted-foreground">Current theme: {theme}</p>
              </div>
              <Button type="button" variant="outline" size="sm" onClick={toggleTheme}>
                Switch to {theme === 'dark' ? 'Light' : 'Dark'} mode
              </Button>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Privacy &amp; Experimental AI Controls</CardTitle>
            <CardDescription>
              SubmitCheck&apos;s core checker runs locally with zero external AI calls. Uploaded
              assignments are never used for model training by default.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-5">
            <label className="flex items-start gap-3 cursor-pointer">
              <input
                type="checkbox"
                checked={aiConsentEnabled}
                onChange={(e) => setAiConsentEnabled(e.target.checked)}
                className="mt-1 h-4 w-4 rounded border-border"
              />
              <div className="space-y-1">
                <p className="text-sm font-medium">
                  Allow optional external AI-assisted feedback (opt-in)
                </p>
                <p className="text-xs text-muted-foreground">
                  Disabled by default. When enabled and a provider is configured by your deployment,
                  document excerpts may be sent to that provider solely for supplementary suggestions.
                </p>
              </div>
            </label>

            <label className="flex items-start gap-3 cursor-pointer border-t border-border pt-4">
              <input
                type="checkbox"
                checked={aiDetectionEnabled}
                onChange={(e) => setAiDetectionEnabled(e.target.checked)}
                className="mt-1 h-4 w-4 rounded border-border"
              />
              <div className="space-y-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <p className="text-sm font-medium">Experimental AI-writing signal checks</p>
                  <Badge variant="unable">Unavailable — No validated model configured</Badge>
                </div>
                <p className="text-xs text-muted-foreground">
                  Statistical text signals have high false-positive rates and can never prove AI
                  authorship. SubmitCheck displays &ldquo;Unavailable&rdquo; rather than generating
                  artificial scores when no validated model is configured.
                </p>
              </div>
            </label>
          </CardContent>
        </Card>

        <div className="flex justify-end">
          <Button type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save Preferences'}
          </Button>
        </div>
      </form>
    </div>
  );
}
