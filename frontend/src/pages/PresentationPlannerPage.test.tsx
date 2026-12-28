import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { vi } from 'vitest';
import { PresentationPlannerPage } from '@/pages/PresentationPlannerPage';
import { api } from '@/lib/api';

describe('PresentationPlannerPage', () => {
  it('renders document-grounded presentation plan, speaking notes, and practice checklist', async () => {
    vi.spyOn(api, 'listGroups').mockResolvedValueOnce([
      {
        id: 'g-1',
        name: 'SE401 Final Project',
        courseCode: 'SE401',
        createdBy: 'u-1',
        members: [
          {
            id: 'm-1',
            groupId: 'g-1',
            memberName: 'Student A',
            memberEmail: 'a@uni.edu',
            role: 'OWNER',
            availabilityHours: 8,
            joinedAt: '2026-12-28T00:00:00Z',
          },
          {
            id: 'm-2',
            groupId: 'g-1',
            memberName: 'Student B',
            memberEmail: 'b@uni.edu',
            role: 'MEMBER',
            availabilityHours: 8,
            joinedAt: '2026-12-28T00:00:00Z',
          },
        ],
        createdAt: '2026-12-28T00:00:00Z',
        updatedAt: '2026-12-28T00:00:00Z',
      },
    ]);

    vi.spyOn(api, 'listPresentations').mockResolvedValueOnce([
      {
        id: 'p-1',
        groupId: 'g-1',
        sourceDocumentFilename: 'My_Final_Report.docx',
        title: 'SE401 Final Project — Presentation Plan',
        totalDurationMinutes: 10,
        practiceChecklist: ['Rehearse transitions between speakers'],
        segments: [
          {
            id: 'seg-1',
            segmentOrder: 0,
            memberId: 'm-1',
            speakerName: 'Student A',
            sectionTitle: '1. Introduction',
            topics: ['1. Introduction'],
            speakingNotes: '• 1. Introduction (Page/Slide 1): Our system checks university briefs.',
            transitionCue: 'Transition to Student B for Methodology.',
            allocatedSeconds: 240,
            sourceSectionHeading: '1. Introduction',
            sourcePage: 1,
          },
        ],
        createdAt: '2026-12-28T00:00:00Z',
        updatedAt: '2026-12-28T00:00:00Z',
      },
    ]);

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <PresentationPlannerPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText(/SE401 Final Project — Presentation Plan/i)).toBeInTheDocument();
    expect(screen.getByText(/Our system checks university briefs/i)).toBeInTheDocument();
    expect(screen.getByText(/Transition to Student B/i)).toBeInTheDocument();

    const checkbox = screen.getByRole('checkbox');
    fireEvent.click(checkbox);
    expect(checkbox).toBeChecked();
  });
});
