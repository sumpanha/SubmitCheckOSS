import { Link } from 'react-router-dom';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';

export function RoadmapPlaceholderPage({
  title,
  phase,
  summary,
  plannedItems,
}: {
  title: string;
  phase: string;
  summary: string;
  plannedItems: string[];
}) {
  return (
    <div className="max-w-2xl space-y-6">
      <div className="space-y-2">
        <Badge variant="roadmap">{phase} — Planned Increment</Badge>
        <h1 className="text-2xl font-bold tracking-tight">{title}</h1>
        <p className="text-sm text-muted-foreground">{summary}</p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Scheduled Capabilities</CardTitle>
          <CardDescription>
            SubmitCheck is built in tested, honest phases—this module is not mocked with fake data.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <ul className="list-disc pl-5 space-y-1.5 text-sm text-muted-foreground">
            {plannedItems.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
          <Link to="/dashboard">
            <Button variant="outline" size="sm">
              Return to Dashboard
            </Button>
          </Link>
        </CardContent>
      </Card>
    </div>
  );
}
