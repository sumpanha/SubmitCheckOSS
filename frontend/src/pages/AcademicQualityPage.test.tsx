import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { vi } from 'vitest';
import { AcademicQualityPage } from '@/pages/AcademicQualityPage';
import { api } from '@/lib/api';

describe('AcademicQualityPage', () => {
  it('displays transparent AI-signals unavailable state and citation results without fake claims', async () => {
    vi.spyOn(api, 'getAssignment').mockResolvedValueOnce({
      id: 'a-1',
      title: 'Research Methods Essay',
      status: 'ANALYZED',
      requirementsConfirmed: true,
      createdAt: '2026-12-28T00:00:00Z',
      updatedAt: '2026-12-28T00:00:00Z',
    });
    vi.spyOn(api, 'listCitationChecks').mockResolvedValueOnce([]);
    vi.spyOn(api, 'listSimilarityCorpus').mockResolvedValueOnce([]);
    vi.spyOn(api, 'listSimilarityChecks').mockResolvedValueOnce([]);
    vi.spyOn(api, 'getRevisionTimeline').mockResolvedValueOnce({
      assignmentId: 'a-1',
      versions: [],
      authorshipDisclaimer: 'Recorded activity is not proof of authorship.',
    });
    vi.spyOn(api, 'checkAiSignals').mockResolvedValueOnce({
      status: 'UNAVAILABLE',
      experimental: true,
      optedIn: true,
      modelConfigured: false,
      message: 'Unavailable — No validated AI-writing detection model is configured.',
      importantLimitations: ['Statistical signals can never prove AI authorship.'],
    });

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter initialEntries={['/assignments/a-1/quality']}>
          <Routes>
            <Route path="/assignments/:id/quality" element={<AcademicQualityPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText(/Academic Quality & Revision History/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /AI Signals/i }));
    fireEvent.click(screen.getByRole('button', { name: /Check Feature Availability/i }));

    expect(await screen.findByText(/Status: UNAVAILABLE/i)).toBeInTheDocument();
    expect(screen.getByText(/Statistical signals can never prove AI authorship/i)).toBeInTheDocument();
  });
});
