import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { ThemeProvider } from '@/context/ThemeContext';
import { AuthProvider } from '@/context/AuthContext';
import { LandingPage } from '@/pages/LandingPage';

describe('LandingPage', () => {
  it('renders SubmitCheck tagline, File A vs File B workflow, and MIT source code footer link', () => {
    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter>
            <LandingPage />
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>
    );

    expect(screen.getByText(/Check smarter\. Submit confidently\./i)).toBeInTheDocument();
    expect(screen.getAllByText(/File A/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/File B/i).length).toBeGreaterThan(0);
    const downloadLink = screen.getByRole('link', { name: /Download MIT Source Code/i });
    expect(downloadLink).toHaveAttribute(
      'href',
      'https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip'
    );
  });
});
